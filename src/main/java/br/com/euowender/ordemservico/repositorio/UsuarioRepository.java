package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findByPapelAndAtivoTrue(Papel papel);
}
