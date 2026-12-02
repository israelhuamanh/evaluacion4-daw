package com.tecsup.mantenimiento.cliente.services;

import com.tecsup.mantenimiento.cliente.dto.ClienteRequestDto;
import com.tecsup.mantenimiento.cliente.dto.ClienteResponseDto;
import com.tecsup.mantenimiento.cliente.exception.ResourceNotFoundException;
import com.tecsup.mantenimiento.cliente.model.Cliente;
import com.tecsup.mantenimiento.cliente.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteServiceImpl(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponseDto> listarTodos() {
        return clienteRepository.findAll()
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDto obtenerPorId(Long id) {
        Cliente cliente = buscarEntidadPorId(id);
        return toResponseDto(cliente);
    }

    @Override
    public ClienteResponseDto crear(ClienteRequestDto request) {
        Cliente nuevo = new Cliente();
        aplicarDatos(nuevo, request);
        Cliente guardado = clienteRepository.save(nuevo);
        return toResponseDto(guardado);
    }

    @Override
    public ClienteResponseDto actualizar(Long id, ClienteRequestDto request) {
        Cliente existente = buscarEntidadPorId(id);
        aplicarDatos(existente, request);
        Cliente actualizado = clienteRepository.save(existente);
        return toResponseDto(actualizado);
    }

    @Override
    public void eliminar(Long id) {
        Cliente existente = buscarEntidadPorId(id);
        clienteRepository.delete(existente);
    }

    private Cliente buscarEntidadPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontro el cliente con ID: " + id));
    }

    private void aplicarDatos(Cliente cliente, ClienteRequestDto request) {
        cliente.setNombres(request.getNombres().trim());
        cliente.setApellidos(request.getApellidos().trim());
        cliente.setTelefono(request.getTelefono() != null ? request.getTelefono().trim() : null);
        cliente.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
    }

    private ClienteResponseDto toResponseDto(Cliente cliente) {
        return new ClienteResponseDto(
                cliente.getId(),
                cliente.getNombres(),
                cliente.getApellidos(),
                cliente.getTelefono(),
                cliente.getEmail()
        );
    }
}
