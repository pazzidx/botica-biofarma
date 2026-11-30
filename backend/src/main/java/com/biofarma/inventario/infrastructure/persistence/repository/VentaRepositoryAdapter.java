package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.domain.exception.UsuarioNoEncontradoException;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.VentaEntity;
import com.biofarma.inventario.infrastructure.persistence.mapper.VentaEntityMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA que implementa el puerto VentaRepository del dominio.
 */
@Repository
public class VentaRepositoryAdapter implements VentaRepository {

    private final SpringDataVentaRepository springDataVentaRepository;
    private final VentaEntityMapper ventaEntityMapper;
    private final EntityManager entityManager;

    public VentaRepositoryAdapter(
            SpringDataVentaRepository springDataVentaRepository,
            VentaEntityMapper ventaEntityMapper,
            EntityManager entityManager
    ) {
        this.springDataVentaRepository = springDataVentaRepository;
        this.ventaEntityMapper = ventaEntityMapper;
        this.entityManager = entityManager;
    }

    @Override
    public List<Venta> listarTodasOrdenadasPorFechaDesc() {
        return springDataVentaRepository.findAllWithUsuarioAndDetallesOrderByFechaVentaDesc()
                .stream()
                .map(ventaEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Venta> listarPorUsuarioOrdenadasPorFechaDesc(Integer idUsuario) {
        return springDataVentaRepository.findByUsuarioIdWithDetallesOrderByFechaVentaDesc(idUsuario)
                .stream()
                .map(ventaEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Venta> listarPorRangoFecha(LocalDateTime inicioInclusivo, LocalDateTime finExclusivo) {
        return springDataVentaRepository.findByFechaVentaRangoWithUsuarioAndDetalles(inicioInclusivo, finExclusivo)
                .stream()
                .map(ventaEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Venta> buscarPorIdConDetalle(Integer idVenta) {
        return springDataVentaRepository.findByIdWithUsuarioAndDetalles(idVenta)
                .map(ventaEntityMapper::toDomain);
    }

    @Override
    public Venta guardar(Venta venta) {
        UsuarioEntity usuario = entityManager.find(UsuarioEntity.class, venta.getIdUsuario());
        if (usuario == null) {
            throw new UsuarioNoEncontradoException(venta.getIdUsuario());
        }
        VentaEntity entity = ventaEntityMapper.toEntity(venta, usuario);
        VentaEntity guardada = springDataVentaRepository.saveAndFlush(entity);
        return ventaEntityMapper.toDomain(guardada);
    }
}
