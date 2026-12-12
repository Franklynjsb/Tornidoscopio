package com.tornidoscopio.tp.dominio;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "consultor")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Consultor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_consultor")
    private Long id;

    @Column(nullable = false, unique = true, length = 15)
    private String usuario;

    @Column(nullable = false, length = 100)
    private String contrasena;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;
}
