# API de Produtos — Paginação, Ordenação, Filtros e Metadados

Entregável da **Semana 6** de Desenvolvimento de APIs e Backend.
API REST em **Spring Boot 3 (Java 17)** com `GET /produtos` paginado, ordenável e filtrável, com metadados e links de navegação (HATEOAS) na resposta.

## Como executar

Pré-requisitos: Java 17+ e Maven (ou use a IDE, por exemplo o IntelliJ).

```bash
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`. Por padrão usa **H2 em memória**, então não precisa instalar banco. Na inicialização são criados **150 produtos** de exemplo.

Para usar **PostgreSQL**, crie o banco `produtos_db` e rode:

```bash
DB_USER=postgres DB_PASSWORD=sua_senha mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Testes automatizados: `mvn test`. O arquivo `requests.http` tem exemplos prontos para o IntelliJ.

## Endpoint

`GET /produtos`

| Parâmetro  | Padrão | Descrição |
|------------|--------|-----------|
| `page`     | `1`    | Página atual (começa em 1). Valores menores que 1 viram 1. |
| `limit`    | `10`   | Itens por página. **Máximo 100**: valores maiores são forçados para 100. |
| `sort`     | `id`   | Campo de ordenação: `id`, `nome`, `preco` ou `categoria`. |
| `order`    | `asc`  | `asc` ou `desc`. |
| `search`   | —      | Busca parcial no nome (sem diferenciar maiúsculas). |
| `categoria`| —      | Filtro exato por categoria (`eletronicos`, `livros`, `moda`, `casa`, `esporte`). |
| `ativo`    | —      | `true` ou `false`. |
| `minPrice` | —      | Preço mínimo (inclusivo). |
| `maxPrice` | —      | Preço máximo (inclusivo). |

### Exemplo

```
GET /produtos?page=2&limit=5&sort=preco&order=desc&categoria=livros&ativo=true&minPrice=100&maxPrice=1500
```

```json
{
  "data": [
    { "id": 31, "nome": "Romance 31", "categoria": "livros", "preco": 1210.45, "ativo": true }
  ],
  "meta": {
    "totalItems": 150,
    "itemsPerPage": 10,
    "currentPage": 1,
    "totalPages": 15,
    "links": {
      "first": "/produtos?page=1&limit=10&sort=id&order=asc",
      "prev": null,
      "next": "/produtos?page=2&limit=10&sort=id&order=asc",
      "last": "/produtos?page=15&limit=10&sort=id&order=asc"
    }
  }
}
```

Os links preservam filtros e ordenação, então o cliente só precisa seguir `next`/`prev`.

### Erros (HTTP 400)

Parâmetros inválidos retornam JSON padronizado, por exemplo `?sort=senha`, `?order=xyz`, `?minPrice=abc` ou `?minPrice=500&maxPrice=100`:

```json
{
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Parâmetro 'sort' inválido: 'senha'. Valores aceitos: [id, nome, preco, categoria].",
  "timestamp": "2026-12-03T14:00:00Z"
}
```

## Decisões de projeto

- **Camadas**: controller (HTTP) → service (regras e validação) → repository (acesso a dados).
- **Filtros dinâmicos com `Specification` (JPA)**: cada filtro só entra na query se foi informado, sem um método de repositório para cada combinação.
- **Teto de `limit` = 100**: protege contra `?limit=9999999`, que tentaria carregar a tabela inteira.
- **Whitelist em `sort`**: o cliente só ordena por campos permitidos, e um campo inexistente vira 400 claro em vez de erro 500.
- **Desempate por `id` na ordenação**: sem isso, itens com o mesmo valor (por exemplo, mesmo preço) podem repetir ou sumir entre páginas.
- **Parâmetros inválidos x fora de faixa**: valores fora de faixa em `page`/`limit` são ajustados; valores sem sentido (`sort`, `order`, tipos errados, faixa de preço invertida) retornam 400.
- **Paginação por OFFSET**: simples e suficiente aqui. Em tabelas enormes e páginas muito altas, `OFFSET` fica lento, e o caminho seria *cursor/keyset pagination*.
- **H2 por padrão, PostgreSQL por perfil**: quem avaliar consegue rodar em um comando, e a configuração de produção fica separada.

## Reflexão

**Por que uma API nunca deve retornar todos os registros do banco de uma vez (`SELECT *` sem `LIMIT`)?**

Porque o servidor precisa carregar todos esses registros na memória para montar a resposta. Com tabelas grandes isso pode causar `OutOfMemoryError` e derrubar a aplicação. Mesmo sem derrubar, a resposta gigante satura a rede, aumenta a latência, sobrecarrega o banco e deixa o cliente lento ou travado. Esse problema também cresce com o tempo: um endpoint que funciona com 100 registros quebra com 10 milhões. E sem limite, qualquer cliente mal-intencionado consegue derrubar o servidor com poucas requisições. Por isso a API controla o volume (`limit` com teto máximo) e entrega os dados por partes.

**Como um padrão consistente de metadados de paginação melhora a vida de quem consome a API?**

Com `totalItems`, `itemsPerPage`, `currentPage`, `totalPages` e os links `first/prev/next/last` em todas as listagens, o frontend pode criar **um único componente de paginação genérico** e reutilizá-lo em qualquer tela. Ele sabe quando desabilitar "anterior"/"próxima", quantas páginas mostrar e qual é a última, sem fazer contas nem montar URLs manualmente. Como o formato é previsível, isso reduz bugs, acelera o desenvolvimento e facilita a manutenção quando a API evolui.
