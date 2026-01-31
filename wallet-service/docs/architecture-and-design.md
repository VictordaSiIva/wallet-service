# Wallet Service - Arquitetura e Design

## 1. Visão Geral da Arquitetura

A arquitetura do Wallet Service será baseada em uma abordagem de microsserviço com um design em camadas (Layered Architecture), utilizando o ecossistema Spring Boot. Esta escolha promove uma clara separação de responsabilidades, facilitando a manutenção, testabilidade e escalabilidade do sistema.

As camadas principais são:

- **Presentation Layer (API):** Responsável por expor os endpoints RESTful para os clientes. Esta camada receberá as requisições HTTP, fará a validação inicial dos dados de entrada (DTOs) e delegará a execução para a camada de serviço. Será implementada com Spring Web (MVC).
- **Service Layer (Business Logic):** Contém a lógica de negócio central da aplicação. Orquestra as operações, como transferências, depósitos e consultas, garantindo a execução de regras de negócio e a consistência transacional. Será gerenciada pelo Spring Framework com anotações `@Service` e `@Transactional`.
- **Data Access Layer (Repository):** Abstrai o acesso ao banco de dados. Será responsável por persistir e consultar as entidades do domínio. A implementação utilizará Spring Data JPA, que simplifica a criação de repositórios.
- **Domain Layer:** O coração do software, contendo as entidades de negócio (ex: `Wallet`, `Transaction`) e seus estados. Estas serão classes POJO (Plain Old Java Object) anotadas com JPA (`@Entity`).

```mermaid
graph TD
    subgraph Wallet Service
        A[API Layer<br>(Controllers)] --> B(Service Layer<br>(Business Logic));
        B --> C(Data Access Layer<br>(Repositories));
        C --> D{Database<br>(PostgreSQL)};
    end

    User --> A;
```

## 2. Escolhas Tecnológicas

| Componente | Tecnologia | Justificativa |
| :--- | :--- | :--- |
| **Framework** | Spring Boot 3.x | Ecossistema robusto e maduro para desenvolvimento de microsserviços em Java, com vasta documentação, comunidade ativa e integração simplificada com outras ferramentas. |
| **Linguagem** | Java 17 | Versão LTS (Long-Term Support) do Java, garantindo estabilidade, segurança e acesso a recursos modernos da linguagem. |
| **Banco de Dados** | PostgreSQL | Banco de dados relacional de código aberto, conhecido por sua robustez, conformidade com o padrão ACID e suporte a funcionalidades avançadas, ideal para aplicações financeiras. |
| **Acesso a Dados** | Spring Data JPA + Hibernate | Padrão para persistência em Java. Simplifica a camada de acesso a dados, permitindo focar na lógica de negócio, enquanto o Hibernate gerencia o mapeamento objeto-relacional (ORM). |
| **Build Tool** | Maven | Ferramenta de gerenciamento de dependências e build amplamente utilizada no ecossistema Java, facilitando a compilação, empacotamento e execução do projeto. |
| **Containerização** | Docker | Padrão de indústria para criar, implantar e executar aplicações em contêineres, garantindo um ambiente consistente desde o desenvolvimento até a produção. |

## 3. Design Patterns e Soluções para Requisitos-Chave

### 3.1. Rastreabilidade e Balanço Histórico (Audit Trail)

Para garantir a **rastreabilidade total** e a capacidade de consultar **balanços históricos**, não armazenaremos o saldo como um campo mutável na tabela de carteiras. Em vez disso, adotaremos uma abordagem inspirada em *Event Sourcing*.

- **Modelo:** Criaremos uma tabela `transactions` que registrará cada movimentação (depósito, saque, transferência) como um evento imutável. Cada registro conterá `wallet_id`, `amount` (positivo para créditos, negativo para débitos), `type`, e `timestamp`.
- **Cálculo do Saldo Atual:** O saldo atual de uma carteira será calculado em tempo real pela soma de todos os valores (`amount`) de suas transações (`SUM(amount) WHERE wallet_id = ?`).
- **Consulta de Saldo Histórico:** O saldo em uma data específica (`T`) será calculado somando os valores de todas as transações da carteira ocorridas até aquele momento (`SUM(amount) WHERE wallet_id = ? AND timestamp <= T`).

Este design oferece uma trilha de auditoria completa e à prova de adulteração por natureza.

### 3.2. Consistência e Controle de Concorrência

A consistência dos dados é crítica em uma aplicação financeira. Para isso, utilizaremos:

- **Transações ACID:** Todas as operações de negócio que modificam o estado (depósito, saque, transferência) serão executadas dentro de um escopo transacional gerenciado pelo Spring (`@Transactional`). Isso garante que operações compostas, como uma transferência (um débito e um crédito), sejam atômicas: ou ambas as partes são concluídas com sucesso, ou nenhuma delas é aplicada.
- **Controle de Concorrência:** Para evitar condições de corrida (ex: dois saques simultâneos que poderiam resultar em um saldo negativo), aplicaremos um **bloqueio pessimista** no nível do banco de dados. Ao iniciar uma transação que modifica uma carteira, faremos um `SELECT ... FOR UPDATE` na linha correspondente da tabela `wallets`. Isso bloqueará a linha, forçando outras transações concorrentes a esperar que a transação atual seja concluída, garantindo a serialização das operações na mesma carteira.

### 3.3. Design da API RESTful

A API será projetada seguindo as melhores práticas REST, utilizando os verbos HTTP e códigos de status de forma semântica.

| Operação | Verbo HTTP | Endpoint | Corpo da Requisição (Exemplo) | Resposta (Sucesso) |
| :--- | :--- | :--- | :--- | :--- |
| Criar Carteira | `POST` | `/wallets` | `{ "userId": "user-123" }` | `201 Created` com a carteira criada |
| Depositar | `POST` | `/wallets/{walletId}/deposits` | `{ "amount": 100.00 }` | `200 OK` com o novo saldo |
| Sacar | `POST` | `/wallets/{walletId}/withdrawals` | `{ "amount": 50.00 }` | `200 OK` com o novo saldo |
| Transferir | `POST` | `/transfers` | `{ "fromWalletId": "uuid1", "toWalletId": "uuid2", "amount": 25.00 }` | `200 OK` |
| Obter Saldo Atual | `GET` | `/wallets/{walletId}/balance` | N/A | `200 OK` com o saldo atual |
| Obter Saldo Histórico | `GET` | `/wallets/{walletId}/balance?at=2026-01-30T10:00:00Z` | N/A | `200 OK` com o saldo na data |

## 4. Estrutura do Projeto

O projeto seguirá a estrutura padrão do Maven, organizada por funcionalidades para promover a coesão.

```
wallet-service/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── recargapay/
│   │   │           └── walletservice/
│   │   │               ├── controller/      # Endpoints REST
│   │   │               ├── dto/             # Data Transfer Objects
│   │   │               ├── service/         # Lógica de negócio
│   │   │               ├── repository/      # Acesso a dados
│   │   │               ├── model/           # Entidades de domínio (JPA)
│   │   │               ├── exception/       # Exceções customizadas
│   │   │               └── WalletServiceApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── ...                # Testes unitários e de integração
├── docs/
│   ├── requirements-analysis.md
│   └── architecture-and-design.md
└── Dockerfile
```
