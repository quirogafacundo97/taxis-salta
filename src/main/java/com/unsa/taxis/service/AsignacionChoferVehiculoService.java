package com.unsa.taxis.service;

import com.unsa.taxis.dto.AsignacionChoferVehiculoDTO;
import com.unsa.taxis.dto.CrearAsignacionRequest;
import com.unsa.taxis.exception.ChoferNoEncontradoException;
import com.unsa.taxis.exception.ConflictoAsignacionException;
import com.unsa.taxis.exception.VehiculoNoEncontradoException;
import com.unsa.taxis.exception.AsignacionNoEncontradaException;
import com.unsa.taxis.model.AsignacionChoferVehiculo;
import com.unsa.taxis.model.Chofer;
import com.unsa.taxis.model.Vehiculo;
import com.unsa.taxis.model.EstadoChofer;
import com.unsa.taxis.repository.AsignacionChoferVehiculoRepository;
import com.unsa.taxis.repository.ChoferRepository;
import com.unsa.taxis.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AsignacionChoferVehiculoService {

    private final AsignacionChoferVehiculoRepository asignacionRepository;
    private final ChoferRepository choferRepository;
    private final VehiculoRepository vehiculoRepository;

    // Lista las asignaciones actualmente vigentes
    @Transactional(readOnly = true)
    public List<AsignacionChoferVehiculoDTO> listarVigentes() {
        return asignacionRepository
                .findByFechaFinIsNullOrderByFechaInicioDescIdDesc()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // Lista el historial completo de asignaciones
    @Transactional(readOnly = true)
    public List<AsignacionChoferVehiculoDTO> listarHistorial() {
        return asignacionRepository
                .findAllByOrderByFechaInicioDescIdDesc()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // Asigna un vehículo o cambia el vehículo actual de un chofer
    @Transactional
    public AsignacionChoferVehiculoDTO asignar(CrearAsignacionRequest request) {

        Chofer chofer = choferRepository
                .buscarPorIdConBloqueo(request.getChoferId())
                .orElseThrow(() ->
                        new ChoferNoEncontradoException(request.getChoferId()));

        Vehiculo vehiculo = vehiculoRepository
                .findById(request.getVehiculoId())
                .orElseThrow(() ->
                        new VehiculoNoEncontradoException(request.getVehiculoId()));

        // Busca la asignación actual del chofer
        var asignacionActual = asignacionRepository
                .findByChoferAndFechaFinIsNull(chofer);

        // Si ya tiene ese mismo vehículo, no genera una nueva asignación
        if (asignacionActual.isPresent()
                && asignacionActual.get().getVehiculo().getId().equals(vehiculo.getId())) {

            return convertirADTO(asignacionActual.get());
        }

        // Para asignar o cambiar de vehículo, el chofer debe estar desconectado
        if (chofer.getEstado() != EstadoChofer.DESCONECTADO) {
            throw new ConflictoAsignacionException(
                    "El chofer debe estar desconectado para asignar o cambiar su vehículo."
            );
        }

        // Verifica que el vehículo no esté asignado a otro chofer
        var asignacionVehiculo = asignacionRepository
                .findByVehiculoAndFechaFinIsNull(vehiculo);

        if (asignacionVehiculo.isPresent()) {
            throw new ConflictoAsignacionException(
                    "El vehículo ya se encuentra asignado a otro chofer.");
        }

        OffsetDateTime ahora = OffsetDateTime.now();

        // Cierra la asignación anterior, si existe
        if (asignacionActual.isPresent()) {
            AsignacionChoferVehiculo anterior = asignacionActual.get();
            anterior.setFechaFin(ahora);
            asignacionRepository.save(anterior);
        }

        // Crea la nueva asignación
        AsignacionChoferVehiculo nueva = AsignacionChoferVehiculo.builder()
                .chofer(chofer)
                .vehiculo(vehiculo)
                .fechaInicio(ahora)
                .fechaFin(null)
                .build();

        AsignacionChoferVehiculo guardada =
                asignacionRepository.save(nueva);

        return convertirADTO(guardada);
    }

    // Libera el vehículo de una asignación vigente
    @Transactional
    public AsignacionChoferVehiculoDTO liberar(Long id) {

        AsignacionChoferVehiculo asignacionInicial = asignacionRepository
                .findById(id)
                .orElseThrow(() -> new AsignacionNoEncontradaException(id));

        // Bloquea al chofer para coordinar con la aceptación de viajes
        Chofer chofer = choferRepository
                .buscarPorIdConBloqueo(asignacionInicial.getChofer().getId())
                .orElseThrow(() ->
                        new ChoferNoEncontradoException(
                                asignacionInicial.getChofer().getId()));

        // Solo se permite liberar el vehículo si el chofer está desconectado
        if (chofer.getEstado() != EstadoChofer.DESCONECTADO) {
            throw new ConflictoAsignacionException(
                    "El chofer debe estar desconectado para liberar su vehículo."
            );
        }

        // Vuelve a consultar la asignación después de obtener el bloqueo
        AsignacionChoferVehiculo asignacion = asignacionRepository
                .findById(id)
                .orElseThrow(() -> new AsignacionNoEncontradaException(id));

        if (asignacion.getFechaFin() != null) {
            throw new ConflictoAsignacionException(
                    "La asignación ya se encuentra finalizada.");
        }

        asignacion.setFechaFin(OffsetDateTime.now());

        AsignacionChoferVehiculo guardada =
                asignacionRepository.save(asignacion);

        return convertirADTO(guardada);
    }

    // Convierte una entidad en su DTO de respuesta
    private AsignacionChoferVehiculoDTO convertirADTO(
            AsignacionChoferVehiculo asignacion) {

        Chofer chofer = asignacion.getChofer();
        Vehiculo vehiculo = asignacion.getVehiculo();

        return AsignacionChoferVehiculoDTO.builder()
                .id(asignacion.getId())
                .choferId(chofer.getId())
                .choferNombre(chofer.getNombre())
                .choferApellido(chofer.getApellido())
                .choferDni(chofer.getDni())
                .vehiculoId(vehiculo.getId())
                .vehiculoPatente(vehiculo.getPatente())
                .vehiculoLicencia(vehiculo.getLicencia())
                .vehiculoMarca(vehiculo.getMarca())
                .vehiculoModelo(vehiculo.getModelo())
                .fechaInicio(asignacion.getFechaInicio())
                .fechaFin(asignacion.getFechaFin())
                .build();
    }
}
