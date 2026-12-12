package com.tornidoscopio.tp.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpresaDTO {
    private Long id;
    private String nombre;
    private String cuit;

    public EmpresaDTO(Long id, String nombre) {
        this.id=id;
        this.nombre=nombre;
    }
}
