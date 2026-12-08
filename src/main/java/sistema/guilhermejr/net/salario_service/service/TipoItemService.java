package sistema.guilhermejr.net.salario_service.service;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import sistema.guilhermejr.net.salario_service.api.mapper.TipoItemMapper;
import sistema.guilhermejr.net.salario_service.api.request.TipoItemRequest;
import sistema.guilhermejr.net.salario_service.api.response.TipoItemResponse;
import net.guilhermejr.seguranca.jwt.AuthenticationCurrentUserService;
import sistema.guilhermejr.net.salario_service.domain.entity.TipoItem;
import sistema.guilhermejr.net.salario_service.domain.repository.ItemRepository;
import sistema.guilhermejr.net.salario_service.domain.repository.TipoItemRepository;
import sistema.guilhermejr.net.salario_service.exception.ExceptionDefault;
import sistema.guilhermejr.net.salario_service.exception.ExceptionNotFound;

import java.util.List;
import java.util.UUID;

@Log4j2
@RequiredArgsConstructor
@Service
public class TipoItemService {

    private final TipoItemRepository tipoItemRepository;
    private final ItemRepository itemRepository;
    private final TipoItemMapper tipoItemMapper;
    private final AuthenticationCurrentUserService authenticationCurrentUserService;

    /** Proventos e depois descontos, cada grupo por descrição. */
    public List<TipoItemResponse> retornarTodos() {

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        return tipoItemMapper.mapList(tipoItemRepository.findAllByUsuarioOrderByTipoDescDescricaoAsc(usuario));

    }

    public List<TipoItemResponse> retornarP() {

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        List<TipoItem> tipoItems = tipoItemRepository.findAllByUsuarioAndTipoAndAtivoTrueOrderByDescricaoAsc(usuario, 'P');

        return tipoItemMapper.mapList(tipoItems);

    }

    public List<TipoItemResponse> retornarD() {

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        List<TipoItem> tipoItems = tipoItemRepository.findAllByUsuarioAndTipoAndAtivoTrueOrderByDescricaoAsc(usuario, 'D');

        return tipoItemMapper.mapList(tipoItems);

    }

    public TipoItemResponse retornaUm(Long id) {

        TipoItem tipoItem = tipoItemExiste(id);
        if (tipoItem != null) {
            return tipoItemMapper.mapObject(tipoItem);
        } else {
            log.error("Tipo Item não retornado: {}", id);
            throw new ExceptionNotFound("Não pode retornar tipo de item. Id não encontrado: " + id);
        }

    }

    @Transactional
    public TipoItemResponse inserir(TipoItemRequest tipoItemRequest) {

        return salvar(tipoItemRequest, null);

    }

    @Transactional
    public TipoItemResponse atualizar(Long id, @Valid TipoItemRequest tipoItemRequest) {

        TipoItem tipoItem = tipoItemExiste(id);
        if (tipoItem != null) {

            // As folhas guardam os totais calculados pelo tipo do item: trocar o tipo de um
            // item já usado deixaria proventos e descontos dessas folhas errados.
            if (!tipoItem.getTipo().equals(tipoItemRequest.getTipo()) && itemRepository.existsByTipoItem(tipoItem)) {
                throw new ExceptionDefault("Este item já foi usado em folhas e não pode trocar entre provento e desconto.");
            }

            validarDescricaoUnica(tipoItemRequest.getDescricao(), id);

            tipoItem.setDescricao(tipoItemRequest.getDescricao().trim());
            tipoItem.setDica(tipoItemRequest.getDica());
            tipoItem.setTipo(tipoItemRequest.getTipo());

            TipoItem tipoItemSave = tipoItemRepository.save(tipoItem);
            return tipoItemMapper.mapObject(tipoItemSave);

        } else {

            log.error("Tipo Item não atualizado: {}", id);
            throw new ExceptionNotFound("Não pode atualizar tipo de item. Id não encontrado: " + id);

        }

    }

    /** Desativado, o item some da nova folha; as folhas já gravadas continuam com ele. */
    @Transactional
    public TipoItemResponse alterarAtivo(Long id, boolean ativo) {

        TipoItem tipoItem = tipoItemExiste(id);
        tipoItem.setAtivo(ativo);
        return tipoItemMapper.mapObject(tipoItemRepository.save(tipoItem));

    }

    // Item de outro usuário responde 404, como um id que não existe.
    private TipoItem tipoItemExiste(Long id) {

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        return tipoItemRepository.findByIdAndUsuario(id, usuario).orElseThrow(() -> new ExceptionNotFound("Tipo item não encontrado: " +  id));

    }

    // Vale entre proventos e descontos e também para itens desativados: nesse caso o
    // caminho é reativar o existente, não cadastrar outro. O índice único da V005 cobre
    // o que escapar daqui (duas gravações ao mesmo tempo).
    private void validarDescricaoUnica(String descricao, Long idAtual) {

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        tipoItemRepository.findAllComMesmaDescricao(usuario, descricao).stream()
                .filter(existente -> !existente.getId().equals(idAtual))
                .findFirst()
                .ifPresent(existente -> {
                    String tipo = existente.getTipo().equals('P') ? "provento" : "desconto";
                    String situacao = existente.getAtivo() ? "" : " (desativado; reative-o em vez de cadastrar outro)";
                    throw new ExceptionDefault("Já existe o " + tipo + " \"" + existente.getDescricao() + "\"" + situacao + ".");
                });

    }

    private TipoItemResponse salvar(TipoItemRequest tipoItemRequest, Long id) {

        validarDescricaoUnica(tipoItemRequest.getDescricao(), id);

        UUID usuario = authenticationCurrentUserService.getCurrentUser().getId();
        TipoItem tipoItem = tipoItemMapper.mapObject(tipoItemRequest);
        tipoItem.setDescricao(tipoItemRequest.getDescricao().trim());

        if (id != null) {
            tipoItem.setId(id);
        }

        tipoItem.setUsuario(usuario);

        TipoItem tipoItemSave = tipoItemRepository.save(tipoItem);
        return tipoItemMapper.mapObject(tipoItemSave);

    }

}
