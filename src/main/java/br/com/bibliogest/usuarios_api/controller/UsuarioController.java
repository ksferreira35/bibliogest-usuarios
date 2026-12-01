package br.com.bibliogest.usuarios_api.controller;

import br.com.bibliogest.usuarios_api.dto.CriarUsuarioRequest;
import br.com.bibliogest.usuarios_api.dto.UsuarioResponse;
import br.com.bibliogest.usuarios_api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Usuários e auditoria")
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController {
  private final UsuarioService service;

  public UsuarioController(UsuarioService service) {
    this.service = service;
  }

  public record Flag(@NotNull Boolean valor) {}

  @Operation(
      summary = "Listar contas",
      description = "Requer JWT com a função ADMINISTRADOR. Use busca para filtrar por nome ou e-mail e pagina e tamanho para paginar.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída.",
      useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente para a operação.", content = @Content)
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @GetMapping("/usuarios")
  public List<UsuarioResponse> listar(
      @RequestParam(defaultValue = "") String busca,
      @RequestParam(defaultValue = "0") int pagina,
      @RequestParam(defaultValue = "20") int tamanho) {
    if (busca.length() > 100)
      throw new IllegalArgumentException("Busca limitada a 100 caracteres.");
    return service.listar(busca.strip(), page(pagina), size(tamanho));
  }

  @Operation(
      summary = "Consultar conta",
      description = "Requer JWT com a função ADMINISTRADOR.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída.",
      useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente para a operação.", content = @Content)
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "404", description = "Conta não encontrada.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @GetMapping("/usuarios/{id}")
  public UsuarioResponse buscar(@PathVariable UUID id) {
    return service.buscar(id.toString());
  }

  @Operation(
      summary = "Criar conta",
      description = "Requer JWT com a função ADMINISTRADOR. Cria a conta com senha temporária. Use uma senha própria para a conta que estiver sendo cadastrada.",
      security = @SecurityRequirement(name = "bearerAuth"),
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          required = true,
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = CriarUsuarioRequest.class),
              examples = @ExampleObject(value = "{\"nome\": \"Pessoa\", \"sobrenome\": \"Exemplo\", \"email\": \"pessoa@example.test\", \"senhaTemporaria\": \"<senha temporária>\"}"))))
  @ApiResponse(responseCode = "201", description = "Recurso criado.",
      useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente para a operação.", content = @Content)
  @ApiResponse(responseCode = "400", description = "Dados inválidos ou senha fora da política.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "409", description = "Já existe uma conta com esses dados.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak ou auditoria indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @PostMapping("/usuarios")
  public ResponseEntity<UsuarioResponse> criar(
      @Valid @RequestBody CriarUsuarioRequest req, Authentication auth) {
    var user = service.criar(auth.getName(), req);
    return ResponseEntity.created(URI.create("/usuarios/api/v1/usuarios/" + user.id())).body(user);
  }

  @Operation(
      summary = "Alterar função de bibliotecário",
      description = "Requer JWT com a função ADMINISTRADOR. Use true para atribuir a função e false para remover.",
      security = @SecurityRequirement(name = "bearerAuth"),
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          required = true,
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = Flag.class),
              examples = @ExampleObject(value = "{\"valor\": true}"))))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo de resposta.",
      content = @Content)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente ou conta protegida. Contas administrativas e técnicas são gerenciadas no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "404", description = "Conta não encontrada.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "409", description = "A própria conta deve ser administrada no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak ou auditoria indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @PutMapping("/usuarios/{id}/bibliotecario")
  public ResponseEntity<Void> role(
      @PathVariable UUID id, @Valid @RequestBody Flag flag, Authentication auth) {
    service.alterarConta(auth.getName(), id.toString(), "BIBLIOTECARIO", flag.valor());
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "Ativar ou desativar conta",
      description = "Requer JWT com a função ADMINISTRADOR. Use true para ativar e false para desativar.",
      security = @SecurityRequirement(name = "bearerAuth"),
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          required = true,
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = Flag.class),
              examples = @ExampleObject(value = "{\"valor\": false}"))))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo de resposta.",
      content = @Content)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente ou conta protegida. Contas administrativas e técnicas são gerenciadas no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "404", description = "Conta não encontrada.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "409", description = "A própria conta deve ser administrada no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak ou auditoria indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @PutMapping("/usuarios/{id}/ativo")
  public ResponseEntity<Void> ativo(
      @PathVariable UUID id, @Valid @RequestBody Flag flag, Authentication auth) {
    service.alterarConta(auth.getName(), id.toString(), "ATIVAR", flag.valor());
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "Encerrar sessões da conta",
      description = "Requer JWT com a função ADMINISTRADOR.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo de resposta.",
      content = @Content)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente ou conta protegida. Contas administrativas e técnicas são gerenciadas no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "404", description = "Conta não encontrada.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "409", description = "A própria conta deve ser administrada no Keycloak.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Keycloak ou auditoria indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @PostMapping("/usuarios/{id}/encerrar-sessoes")
  public ResponseEntity<Void> logout(@PathVariable UUID id, Authentication auth) {
    service.alterarConta(auth.getName(), id.toString(), "ENCERRAR_SESSOES", false);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "Consultar auditoria administrativa",
      description = "Requer JWT com a função ADMINISTRADOR. Lista paginada dos registros de administração de contas.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída.",
      useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "JWT ausente, inválido ou expirado.", content = @Content)
  @ApiResponse(responseCode = "403", description = "Função insuficiente para a operação.", content = @Content)
  @ApiResponse(responseCode = "400", description = "Parâmetros inválidos ou corpo da requisição malformado.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(responseCode = "503", description = "Auditoria indisponível.",
      content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  @GetMapping("/auditoria")
  public List<Map<String, Object>> audit(
      @RequestParam(defaultValue = "0") int pagina,
      @RequestParam(defaultValue = "20") int tamanho) {
    return service.auditoria(page(pagina), size(tamanho));
  }

  private static int page(int n) {
    if (n < 0 || n > 100000) throw new IllegalArgumentException("Página inválida.");
    return n;
  }

  private static int size(int n) {
    return Math.max(1, Math.min(20, n));
  }
}
