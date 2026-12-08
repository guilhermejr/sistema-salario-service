package sistema.guilhermejr.net.salario_service.domain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sistema.guilhermejr.net.salario_service.domain.entity.TipoItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TipoItemRepository extends JpaRepository<TipoItem, Long> {
    List<TipoItem> findAllByUsuarioOrderByTipoDescDescricaoAsc(UUID usuario);

    Optional<TipoItem> findByIdAndUsuario(Long id, UUID usuario);

    List<TipoItem> findAllByUsuarioAndTipoAndAtivoTrueOrderByDescricaoAsc(UUID usuario, Character p);

    /** Mesma descrição do usuário, sem diferenciar maiúsculas nem espaços nas pontas; ativo ou não. */
    @Query("""
            select t from TipoItem t
             where t.usuario = :usuario
               and lower(trim(t.descricao)) = lower(trim(:descricao))
            """)
    List<TipoItem> findAllComMesmaDescricao(UUID usuario, String descricao);
}
