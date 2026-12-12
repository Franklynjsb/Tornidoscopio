package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Empresa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EmpresaDAOImpl implements IEmpresaDAO{

    @PersistenceContext
    private EntityManager em;

    @Override
    public Empresa buscarPorId(Long id){
        if(id == null){
            return null;
        }
        return em.find(Empresa.class, id);
    }

    @Override
    public List<Empresa> buscarTodas(){
        return em.createQuery("SELECT e FROM Empresa e ORDER BY e.nombre", Empresa.class)
                .getResultList();
    }
}
