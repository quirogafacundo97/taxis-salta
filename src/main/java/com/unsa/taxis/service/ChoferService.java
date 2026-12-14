package com.unsa.taxis.service;

import com.unsa.taxis.dto.ChoferCercanoResponse;
import com.unsa.taxis.dto.CrearChoferRequest;
import com.unsa.taxis.dto.CambiarActivoChoferRequest;
import com.unsa.taxis.dto.RestablecerPasswordRequest;
import com.unsa.taxis.exception.ChoferNoEncontradoException;
import com.unsa.taxis.exception.DniChoferDuplicadoException;
import com.unsa.taxis.exception.TelefonoChoferDuplicadoException;
import com.unsa.taxis.exception.ConflictoAsignacionException;
import com.unsa.taxis.model.*;
import com.unsa.taxis.repository.ChoferRepository;
import com.unsa.taxis.repository.RolRepository;
import com.unsa.taxis.repository.UsuarioRepository;
import com.unsa.taxis.repository.AsignacionChoferVehiculoRepository;
import com.unsa.taxis.repository.ViajeRepository;
import com.unsa.taxis.exception.UsuarioChoferNoEncontradoException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@Service
public class ChoferService {

    private final ChoferRepository choferRepository;
    private final CalculadorDistanciaService calculadorDistanciaService;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AsignacionChoferVehiculoRepository asignacionRepository;
    private final ViajeRepository viajeRepository;

    public ChoferService(
            ChoferRepository choferRepository,
            CalculadorDistanciaService calculadorDistanciaService,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            AsignacionChoferVehiculoRepository asignacionRepository,
            ViajeRepository viajeRepository) {

        this.choferRepository = choferRepository;
        this.calculadorDistanciaService = calculadorDistanciaService;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.asignacionRepository = asignacionRepository;
        this.viajeRepository = viajeRepository;
    }

    public List<Chofer> listarTodos() {
        return choferRepository.findAll();
    }

    public Chofer buscarPorId(Long id) {
        return choferRepository.findById(id)
                .orElseThrow(() -> new ChoferNoEncontradoException(id));
    }

    @Transactional
    public Chofer crear(CrearChoferRequest request) {

        String dni = request.dni().trim();
        String telefono = request.telefonoContacto().trim();

        if (choferRepository.findByDni(dni).isPresent()
                || usuarioRepository.existsByUsername(dni)) {
            throw new DniChoferDuplicadoException(dni);
        }

        if (choferRepository.findByTelefonoContacto(telefono).isPresent()) {
            throw new TelefonoChoferDuplicadoException(telefono);
        }

        Rol rolChofer = rolRepository.findByNombre("ROLE_CHOFER")
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol ROLE_CHOFER en la base de datos"
                ));

        Chofer chofer = Chofer.builder()
                .nombre(request.nombre().trim())
                .apellido(request.apellido().trim())
                .dni(dni)
                .telefonoContacto(telefono)
                .habilitadoAmt(request.habilitadoAmt())
                .activo(true)
                .estado(EstadoChofer.DESCONECTADO)
                .build();

        chofer = choferRepository.save(chofer);

        Usuario usuario = Usuario.builder()
                .username(dni)
                .password(passwordEncoder.encode(request.passwordInicial()))
                .nombreCompleto(chofer.getNombre() + " " + chofer.getApellido())
                .activo(true)
                .debeCambiarPassword(true)
                .chofer(chofer)
                .roles(new HashSet<>(java.util.Set.of(rolChofer)))
                .build();

        usuarioRepository.save(usuario);

        return chofer;
    }

    @Transactional
    public Chofer cambiarActivo(Long id, CambiarActivoChoferRequest request) {

        Chofer chofer = buscarPorId(id);

        boolean activo = request.activo();

        chofer.setActivo(activo);

        usuarioRepository.findByChoferId(id).ifPresent(usuario -> {
            usuario.setActivo(activo);
            usuarioRepository.save(usuario);
        });

        return choferRepository.save(chofer);
    }

    @Transactional
    public Chofer actualizarTelefono(
            Long id,
            String nuevoTelefono) {

        Chofer chofer = buscarPorId(id);

        String telefono = nuevoTelefono.trim();

        boolean telefonoEnUso = choferRepository
                .findByTelefonoContacto(telefono)
                .filter(otroChofer -> !otroChofer.getId().equals(id))
                .isPresent();

        if (telefonoEnUso) {
            throw new TelefonoChoferDuplicadoException(telefono);
        }

        chofer.setTelefonoContacto(telefono);

        return choferRepository.save(chofer);
    }

    public Chofer actualizarUbicacion(
            Long id,
            Double latitud,
            Double longitud) {

        Chofer chofer = buscarPorId(id);

        chofer.setLatitud(latitud);
        chofer.setLongitud(longitud);

        return choferRepository.save(chofer);
    }

    @Transactional
    public Chofer cambiarEstado(Long id, EstadoChofer nuevoEstado) {

        Chofer chofer = buscarPorId(id);

        EstadoChofer estadoActual = chofer.getEstado();

        // Si solicita el mismo estado, no hace falta modificar nada.
        if (estadoActual == nuevoEstado) {
            return chofer;
        }

        // No se permite establecer OCUPADO manualmente.
        if (nuevoEstado == EstadoChofer.OCUPADO) {
            throw new ConflictoAsignacionException(
                    "El estado OCUPADO se establece automáticamente al iniciar un viaje."
            );
        }

        // Para conectarse, debe estar activo y habilitado por AMT.
        if (nuevoEstado == EstadoChofer.LIBRE) {

            if (!chofer.getActivo() || !chofer.getHabilitadoAmt()) {
                throw new ConflictoAsignacionException(
                        "No podés conectarte porque tu cuenta no está activa o habilitada por AMT."
                );
            }

            boolean tieneVehiculoAsignado = asignacionRepository
                    .findByChoferAndFechaFinIsNull(chofer)
                    .isPresent();

            if (!tieneVehiculoAsignado) {
                throw new ConflictoAsignacionException(
                        "No podés conectarte porque no tenés un vehículo asignado."
                );
            }

            if (estadoActual != EstadoChofer.DESCONECTADO) {
                throw new ConflictoAsignacionException(
                        "No se puede realizar esta transición de estado."
                );
            }
        }

        // Para desconectarse, no debe tener un viaje en curso.
        if (nuevoEstado == EstadoChofer.DESCONECTADO) {

            if (estadoActual != EstadoChofer.LIBRE) {
                throw new ConflictoAsignacionException(
                        "No se puede realizar esta transición de estado."
                );
            }

            boolean tieneViajeEnCurso = viajeRepository
                    .existsByChofer_IdAndEstado(
                            id,
                            EstadoViaje.EN_CURSO
                    );

            if (tieneViajeEnCurso) {
                throw new ConflictoAsignacionException(
                        "No podés desconectarte mientras tenés un viaje en curso."
                );
            }
        }

        chofer.setEstado(nuevoEstado);

        return choferRepository.save(chofer);
    }

    @Transactional
    public Chofer liberarAlFinalizarViaje(Long id) {

        Chofer chofer = buscarPorId(id);

        if (chofer.getEstado() != EstadoChofer.OCUPADO) {
            throw new ConflictoAsignacionException(
                    "El chofer no está ocupado."
            );
        }

        chofer.setEstado(EstadoChofer.LIBRE);

        return choferRepository.save(chofer);
    }

    public List<Chofer> listarDisponibles() {

        return choferRepository
                .findByEstadoAndHabilitadoAmtAndActivo(
                        EstadoChofer.LIBRE,
                        true,
                        true
                )
                .stream()
                .filter(chofer ->
                        chofer.getLatitud() != null
                                && chofer.getLongitud() != null
                )
                .toList();
    }

    public List<ChoferCercanoResponse> buscarChoferesCercanos(
            Double latitud,
            Double longitud,
            Double radioKm) {

        double radioMetros = radioKm * 1000;

        return listarDisponibles().stream()
                .map(chofer -> {

                    double distancia = calculadorDistanciaService
                            .calcularDistanciaMetros(
                                    latitud,
                                    longitud,
                                    chofer.getLatitud(),
                                    chofer.getLongitud()
                            );

                    return ChoferCercanoResponse.builder()
                            .chofer(chofer)
                            .distanciaMetros(distancia)
                            .build();
                })
                .filter(resultado ->
                        resultado.getDistanciaMetros() <= radioMetros
                )
                .sorted(Comparator.comparing(
                        ChoferCercanoResponse::getDistanciaMetros
                ))
                .toList();
    }

    public Optional<Viaje> obtenerViajeActivo(Long choferId) {
        return viajeRepository
                .findFirstByChofer_IdAndEstadoInOrderByFechaCreacionDesc(
                        choferId,
                        List.of(
                                EstadoViaje.ACEPTADO,
                                EstadoViaje.EN_CURSO
                        )
                );
    }

    @Transactional
    public void restablecerPassword(Long id, RestablecerPasswordRequest request) {

        Chofer chofer = choferRepository.findById(id)
                .orElseThrow(() -> new ChoferNoEncontradoException(id));

        Usuario usuario = usuarioRepository.findByChoferId(id)
                .orElseThrow(() -> new UsuarioChoferNoEncontradoException(id));

        usuario.setPassword(passwordEncoder.encode(request.passwordTemporal()));
        usuario.setDebeCambiarPassword(true);

        usuarioRepository.save(usuario);
    }
}