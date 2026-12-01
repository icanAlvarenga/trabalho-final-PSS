# Burger Express API

API REST de uma hamburgueria (Sistema de Delivery) — Projeto de Sistemas de Software, Tema 2: Arquitetura REST
com Spring Boot e Postman. Somente backend; a demonstração é feita pelo Postman.

> **Pagamento é apenas simulado.** Nenhum dado real de cartão, CVV, senha ou dado bancário é coletado ou armazenado.

## Tecnologias

- Java 21
- Apache Maven 3.9+
- Spring Boot 3.4.x (Web, Data JPA, Validation)
- H2 (banco em memória) — os dados são recriados a cada execução
- JUnit 5, Mockito e Spring Boot Test

## Pré-requisitos

```bash
java -version   # deve indicar 21
mvn -version    # Maven 3.9+ usando Java 21
```

## Como executar

```bash
git clone https://github.com/icanAlvarenga/trabalho-final-PSS.git
cd trabalho-final-PSS
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`. URL base: `http://localhost:8080/api/v1`.
Para reiniciar o banco (H2 em memória), basta parar e subir a aplicação novamente.

## Como testar

```bash
mvn test
```

## Endpoints implementados (Parte 1 — Clientes e Endereços)

| Método | Rota | Resultado |
|--------|------|-----------|
| POST | `/api/v1/clientes` | 201 Created |
| GET | `/api/v1/clientes` | 200 OK |
| GET | `/api/v1/clientes/{id}` | 200 OK ou 404 |
| PUT | `/api/v1/clientes/{id}` | 200 OK, 400, 404 ou 409 (e-mail duplicado) |
| DELETE | `/api/v1/clientes/{id}` | 204, 404 ou 409 (cliente com histórico) |
| POST | `/api/v1/clientes/{id}/enderecos` | 201 Created, 400 ou 404 |
| GET | `/api/v1/clientes/{id}/enderecos` | 200 OK ou 404 |

As demais partes (catálogo, pedidos, workflow, pagamentos e entregas) complementam esta tabela.

### Exemplo

```http
POST http://localhost:8080/api/v1/clientes
Content-Type: application/json

{ "nome": "Maria Silva", "email": "maria@example.com", "telefone": "27999998888" }
```

### Formato padronizado de erro

```json
{
  "status": 409,
  "title": "Conflito de estado",
  "detail": "Já existe um cliente cadastrado com o e-mail informado.",
  "path": "/api/v1/clientes"
}
```

# Burger Express API: roteiro de teste

Fluxo: **1 categoria → 2 produtos → 1 cliente → 1 endereço → 1 pedido → pagamento → cozinha → entrega**

## Antes de começar

1. Na pasta do projeto, suba a API (Java 21 e Maven):

```bash
mvn spring-boot:run
```

2. Servidor: `http://localhost:8080`
3. Para cada passo, crie uma requisição, escolha o método, cole a URL e, se houver JSON, cole em **Body → raw → JSON** (cabeçalho `Content-Type: application/json`).

> ⚠️ **Siga a ordem.** Os IDs usados aqui (1 e 2) só valem com a API recém-iniciada. O banco fica em memória: para recomeçar do zero, pare a API (`Ctrl+C`) e suba de novo.

> ⚠️ **Atenção às URLs:** categorias e produtos usam `/api/...`. Todo o resto usa `/api/v1/...`.

---

## Parte 1: Cadastros

### 1. Criar categoria

**POST** `http://localhost:8080/api/categorias`

```json
{
  "nome": "Lanches",
  "descricao": "Lanches e bebidas"
}
```

✅ **201 Created**, `id: 1`

### 2. Criar produto 1

**POST** `http://localhost:8080/api/produtos`

```json
{
  "nome": "X-Burger",
  "descricao": "Hamburguer com queijo",
  "preco": 25.00,
  "estoque": 10,
  "categoriaId": 1
}
```

✅ **201 Created**, `id: 1`

### 3. Criar produto 2

**POST** `http://localhost:8080/api/produtos`

```json
{
  "nome": "Refrigerante",
  "descricao": "Lata 350ml",
  "preco": 7.00,
  "estoque": 20,
  "categoriaId": 1
}
```

✅ **201 Created**, `id: 2`

### 4. Consultar o cardápio

**GET** `http://localhost:8080/api/produtos?disponivel=true`

✅ **200 OK**, lista com os 2 produtos

### 5. Criar cliente

**POST** `http://localhost:8080/api/v1/clientes`

```json
{
  "nome": "Maria Silva",
  "email": "maria@example.com",
  "telefone": "27999998888"
}
```

✅ **201 Created**, `id: 1`

### 6. Criar endereço do cliente

**POST** `http://localhost:8080/api/v1/clientes/1/enderecos`

```json
{
  "cep": "29500000",
  "rua": "Rua das Flores",
  "numero": "100",
  "bairro": "Centro",
  "cidade": "Alegre",
  "principal": true
}
```

✅ **201 Created**, `id: 1`

---

## Parte 2: Pedido e pagamento

### 7. Criar pedido

**POST** `http://localhost:8080/api/v1/pedidos`

```json
{
  "clienteId": 1,
  "enderecoId": 1,
  "observacoes": "Sem cebola",
  "itens": [
    { "produtoId": 1, "quantidade": 2 },
    { "produtoId": 2, "quantidade": 1 }
  ]
}
```

✅ **201 Created**, `status: AGUARDANDO_PAGAMENTO`, `total: 57.00`

💬 O total é calculado no servidor (2 × 25,00 + 1 × 7,00). O cliente não envia preço.

### 8. Conferir a baixa no estoque

**GET** `http://localhost:8080/api/produtos`

✅ **200 OK**, X-Burger com estoque **8** e Refrigerante com **19**

### 9. Pagar o pedido (simulado)

**POST** `http://localhost:8080/api/v1/pedidos/1/pagamentos`

```json
{
  "metodo": "PIX",
  "resultadoSimulado": "APROVADO"
}
```

✅ **201 Created**, `status: APROVADO`, `valor: 57.00`. O pedido passa para `CONFIRMADO`.

### 10. ❌ Erro proposital: pagar de novo

Reenvie a requisição do passo 9.

✅ **409 Conflict**: "O pedido 1 já possui um pagamento aprovado."

---

## Parte 3: Cozinha e entrega

### 11. Iniciar o preparo

**PATCH** `http://localhost:8080/api/v1/pedidos/1/status`

```json
{ "status": "EM_PREPARACAO" }
```

✅ **200 OK**, `status: EM_PREPARACAO`

### 12. Pedido pronto

**PATCH** `http://localhost:8080/api/v1/pedidos/1/status`

```json
{ "status": "PRONTO_PARA_ENVIO" }
```

✅ **200 OK**, `status: PRONTO_PARA_ENVIO`

### 13. Criar a entrega

**POST** `http://localhost:8080/api/v1/pedidos/1/entregas`

```json
{
  "nomeEntregador": "Joao",
  "observacoes": "Tocar a campainha"
}
```

✅ **201 Created**, `id: 1`, `status: AGUARDANDO_COLETA`

### 14. Saiu para entrega

**PATCH** `http://localhost:8080/api/v1/entregas/1/status`

```json
{ "status": "EM_ROTA" }
```

✅ **200 OK**, `status: EM_ROTA`. O pedido passa para `EM_ENTREGA`.

### 15. Entregue

**PATCH** `http://localhost:8080/api/v1/entregas/1/status`

```json
{ "status": "ENTREGUE" }
```

✅ **200 OK**, `status: ENTREGUE`

### 16. Consultar o pedido final

**GET** `http://localhost:8080/api/v1/pedidos/1`

✅ **200 OK**, `status: ENTREGUE`, `total: 57.00`

---

## Parte 4: Outros erros (se sobrar tempo)

### A. Estoque insuficiente

**POST** `http://localhost:8080/api/v1/pedidos`

```json
{
  "clienteId": 1,
  "enderecoId": 1,
  "itens": [
    { "produtoId": 1, "quantidade": 100 }
  ]
}
```

✅ **409 Conflict**: "Estoque insuficiente para o produto 'X-Burger'. Disponível: 8, solicitado: 100."

### B. Dado inválido

**POST** `http://localhost:8080/api/v1/clientes`

```json
{
  "nome": "Pedro",
  "email": "email-errado",
  "telefone": "27999997777"
}
```

✅ **400 Bad Request**: "email: deve ser um e-mail válido"

### C. Recurso inexistente

**GET** `http://localhost:8080/api/v1/pedidos/999`

✅ **404 Not Found**: "Pedido com id 999 não encontrado."

### D. Cancelar pedido já entregue

**POST** `http://localhost:8080/api/v1/pedidos/1/cancelamento` (sem body)

✅ **409 Conflict**: o cancelamento só é permitido em `AGUARDANDO_PAGAMENTO`.

---

## Se der errado na hora

| O que apareceu | Causa provável |
|---|---|
| Conexão recusada | A API não está rodando. |
| 404 "Rota inexistente." | URL errada. Confira `/api` ou `/api/v1`. |
| 404 "... não encontrado" | Um passo foi pulado ou o ID é outro. Use o `id` que veio na resposta. |
| 409 no cadastro (já existe) | O passo já foi executado. Siga em frente ou reinicie a API. |
| 409 na mudança de status | Status fora de ordem. Consulte o pedido (passo 16) para ver o atual. |
| 400 "JSON malformado" | Copie o JSON de novo, incluindo as chaves `{ }`. |
| 415 | Selecione **raw → JSON** no Body. |

## Link Apresentação
https://docs.google.com/presentation/d/1TK75EFJGhvNP5vdgeelj1srzpSZE-tIuyGtyXTJqmQ0/edit?usp=sharing
