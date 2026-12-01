# UNIVERSIDADE DE MOGI DAS CRUZES — UMC
## ENGENHARIA DE SOFTWARE — 5º SEMESTRE | PADRÕES DE PROJETO (PP)

# POUSADA PARADISO — ROTEIRO DE APRESENTAÇÃO M2
**Aluno:** Marco Antonio Lopes Pedro (G14 · cluster azul)  
**Docentes:** Prof. Me. Wolley W. Silva & Profa. Dra. Danielle Martin  
**Apresentação:** 01/12/2026, 19:10 · laboratório 2T27  
**Sistema no ar:** https://pousa-patterns.onrender.com · **Repositório:** https://github.com/Marcolopes-malp/Pousa-Patterns

---

## 1. Antes de entrar na sala

- [ ] Abrir https://pousa-patterns.onrender.com/api **5 minutos antes**. O plano gratuito do Render dorme e leva cerca de 1 minuto para acordar.
- [ ] Deixar abertos:
  1. o README no GitHub;
  2. o site no Render;
  3. a IDE com os arquivos da seção 4;
  4. um terminal na pasta `Pousa-Patterns`;
  5. os diagramas em `docs/uml`.
- [ ] Rodar `mvn test` uma vez antes, para o Maven não baixar nada na hora.
- [ ] Copiar os comandos da seção 3 para um bloco de notas.

---

## 2. Roteiro cronometrado (~13 min)

Cada etapa mostra o critério da nota que ela cobre.

| # | Tempo | Etapa | O que mostrar e falar | Critério |
| :-: | :-: | :--- | :--- | :--- |
| 1 | 0:30 | **Abertura** | G14, trabalho individual. Pousada Paradiso: gestão de reservas em **Java 17 puro**, sem framework (Servlets, Tomcat e JDBC). A entidade principal é a `Reserva`, com 11 atributos de negócio. Na M2 entraram Decorator, SOLID (DIP e Liskov), Calistenia, API REST, mais testes e deploy. | — |
| 2 | 1:00 | **No ar e no GitHub** | Abrir o site no Render: o sistema está no ar, com Docker e Tomcat. Abrir o README no GitHub e mostrar a seção "Entrega M2", os padrões, os diagramas e como executar. | Deploy profissional (bônus) · GitHub + README |
| 3 | 3:00 | **API REST ao vivo** | Rodar os comandos da seção 3, na ordem. Mostrar os verbos HTTP, `201` com `Location`, os links HATEOAS, os códigos de erro e os relacionamentos 1:1 e 1:N pelas rotas. | Padrões REST · Relacionamentos 1:1 e 1:N |
| 4 | 3:00 | **Decorator, o padrão obrigatório** | Abrir `ReservaRepositorioDecorator` e as três filhas. Mostrar a pilha em `Dependencias.decorarRepositorioDeReservas`. Ligar com o `GET /api/auditoria` que acabou de rodar: aquele registro foi feito pelo Decorator de Auditoria. Depois mostrar o segundo Decorator, o das rotas: `ExigeAutenticacao` e `ExigeRecepcao`. | Decorator sem framework |
| 5 | 2:00 | **SOLID, Calistenia e outros padrões** | DIP: as 3 interfaces de repositório e a classe `Dependencias`. Liskov: os decorators substituem o DAO, e há a `RecursoNaoEncontradoException`. SRP e OCP: cada decorator faz uma coisa só, e dá para criar outro sem mudar o DAO. Calistenia: `Periodo` e `RegistroAuditoria`. Os padrões da M1 continuam: Command, Builder, Factory Method, Strategy e State. | SOLID · Calistenia · demais padrões |
| 6 | 1:00 | **Diagramas** | Abrir `diagrama_classes_arquitetura_uml.png`, com os pacotes `dao.decorator` e `api.decorator` em âmbar e as interfaces DIP em verde-água. Depois abrir `diagrama_sequencia_api_uml.png`, com o POST passando pelos decorators e os erros em vermelho. | Diagramas de Classes e de Sequência |
| 7 | 1:30 | **Testes** | Rodar `mvn test`: **75 testes, 0 falhas**. Abrir `ReservaRepositorioDecoratorTest` e mostrar os nomes `auditoriaNaoRegistraFalhas` e `pilhaCompletaSubstituiORepositorioOriginal`. Mostrar a pasta `src/test/java/suporte`, com repositórios em memória que rodam sem banco graças ao DIP. | Testes unitários automatizados |
| 8 | 0:30 | **Segurança** | Senhas com PBKDF2 e salt, tokens CSRF e escape de HTML contra XSS (já da M1). Na API, os decorators de rota devolvem 401 e 403, o corpo tem limite de 64 KB (413) e o JSON é exigido (415). | Mitigação de vulnerabilidades (bônus) |
| 9 | 0:30 | **Fechamento** | "O Decorator foi aplicado duas vezes, no repositório e nas rotas, sem framework. O ReservaService não sabe que os decorators existem, porque só conhece a interface. Isso é DIP e Liskov na prática." | — |

**Se faltar tempo:** corte a etapa 8 e encurte a etapa 5. As etapas 3, 4 e 7 valem mais.

---

## 3. Comandos da demonstração da API

Rode no terminal do Mac, ou no Git Bash se for Windows. Todos foram testados no Render em 01/12.

```bash
B=https://pousa-patterns.onrender.com

# 1. Índice da API (público)
curl $B/api

# 2. Sem login → 401 (o Decorator ExigeAutenticacao barra)
curl -i $B/api/reservas/1

# 3. Login como recepção (guarda o cookie da sessão)
curl -c c.txt -H "Content-Type: application/json" \
  -d '{"email":"recepcao@pousada.com.br","senha":"admin123"}' $B/api/sessao

# 4. Criar reserva → 201 Created + Location (anote o id que voltar)
curl -i -b c.txt -H "Content-Type: application/json" \
  -d '{"acomodacaoId":4,"dataCheckIn":"2026-12-10","dataCheckOut":"2026-12-13","quantidadeHospedes":2,"formaPagamento":"PIX","servicos":["cafe","spa"],"hospedeId":2}' \
  $B/api/reservas

# 5. Relacionamentos (troque 5 pelo id que voltou no passo 4)
curl -b c.txt $B/api/reservas/5/servicos      # 1:N  reserva → serviços
curl -b c.txt $B/api/reservas/5/hospede       # 1:1  reserva → hóspede titular
curl -b c.txt $B/api/hospedes/2/reservas      # 1:N  hóspede → reservas

# 6. Auditoria: registrada pelo Decorator AuditoriaReservaRepositorio
curl -b c.txt $B/api/auditoria

# 7. Erros do padrão REST
curl -i -b c.txt -d '{}' $B/api/reservas              # 415: faltou Content-Type JSON
curl -i -X PATCH -b c.txt $B/api/reservas/5           # 405 + cabeçalho Allow
curl -i -b c.txt $B/api/reservas/9999                 # 404
curl -b c.txt -H "Content-Type: application/json" \
  -d '{"acomodacaoId":4,"dataCheckIn":"2027-03-12","dataCheckOut":"2027-03-10","quantidadeHospedes":2,"formaPagamento":"PIX","hospedeId":2}' \
  $B/api/reservas                                     # 400: o Decorator de Validação barra

# 8. Cliente comum tentando a área da recepção → 403 (Decorator ExigeRecepcao)
curl -c cli.txt -H "Content-Type: application/json" \
  -d '{"email":"marco.pedro@pousada.com.br","senha":"123456"}' $B/api/sessao
curl -i -b cli.txt $B/api/auditoria
```

> Se o passo 4 responder **409**, a regra de vagas está funcionando: a acomodação não tem vaga naquele período. Diga isso à banca e troque as datas.

---

## 4. Onde está cada coisa no código

| Tema | Arquivo | O que apontar |
| :--- | :--- | :--- |
| Decorator (repositório) | `dao/decorator/ReservaRepositorioDecorator.java` | Implementa `ReservaRepositorio` **e** guarda um `ReservaRepositorio` (`decorado`) |
| Decorators concretos | `ValidacaoReservaRepositorio`, `AuditoriaReservaRepositorio`, `LogReservaRepositorio` | Cada um faz uma coisa e chama `super`, que repassa ao decorado |
| Montagem da pilha | `config/Dependencias.java` → `decorarRepositorioDeReservas` | `new Log(new Auditoria(new Validacao(new ReservaDAO())))` |
| Decorator (rotas) | `api/decorator/ManipuladorRotaDecorator.java` | `tratar()` é final: chama `verificar()` e só depois repassa |
| Uso dos decorators de rota | `api/ConfiguracaoApi.java` | `autenticado(...)` e `recepcao(...)` embrulham cada rota |
| DIP | `dao/ReservaRepositorio.java`, `HospedeRepositorio`, `AcomodacaoRepositorio` | O `ReservaService` e os Commands recebem interfaces pelo construtor |
| Liskov | `service/RecursoNaoEncontradoException.java` | `extends IllegalArgumentException`: funciona onde se espera a classe mãe |
| Calistenia | `model/Periodo.java` e `dao/decorator/RegistroAuditoria.java` | Envolver tipos primitivos (o período sempre é válido) e coleção de primeira classe |
| API REST | `api/RoteadorApi.java` | Converte exceções em status HTTP (400, 403, 404, 405, 409, 415, 500) |
| Testes | `src/test/java/dao/decorator`, `service/ReservaServiceUnitarioTest`, `api/ApiRestTest` | 12 + 6 + 15 testes novos; fakes em `src/test/java/suporte` |

---

## 5. Perguntas prováveis da banca (também é revisão para a prova de 02/12)

* **P: Por que Decorator e não herança?**  
  **R:** Com herança, cada combinação (log + auditoria, só validação…) viraria uma subclasse. Com Decorator, eu combino comportamentos em tempo de execução, empilhando objetos que têm a mesma interface. O `ReservaDAO` não foi alterado.

* **P: A ordem dos decorators importa?**  
  **R:** Sim. A ordem é Log → Auditoria → Validação → DAO. A Validação fica mais perto do DAO, então nada inválido chega ao banco. A Auditoria fica por fora dela, então só registra o que passou e foi gravado. O Log fica por fora de todos e mede o tempo da operação inteira, inclusive as falhas.

* **P: Onde está o DIP?**  
  **R:** As classes de alto nível (`ReservaService`, Commands, recursos da API) dependem das interfaces `ReservaRepositorio`, `HospedeRepositorio` e `AcomodacaoRepositorio`, não dos DAOs. Quem decide a implementação concreta é a `Dependencias` (composition root). Por isso os testes usam repositórios em memória, sem banco.

* **P: Dê um exemplo de Liskov no projeto.**  
  **R:** Qualquer decorator pode substituir o `ReservaDAO`, porque todos cumprem o mesmo contrato de `ReservaRepositorio`. O teste `pilhaCompletaSubstituiORepositorioOriginal` prova isso. Outro exemplo: `RecursoNaoEncontradoException` estende `IllegalArgumentException`, então o código antigo continua funcionando, e a API ainda consegue responder 404 em vez de 400.

* **P: Por que "sem framework"?**  
  **R:** Porque o padrão está escrito à mão: interface, classe abstrata que guarda o "decorado" e classes concretas. Não há anotação nem proxy gerado por framework.

* **P: O que torna a API REST?**  
  **R:** Recursos com nomes de substantivo (`/reservas`, `/hospedes`), verbos HTTP com significado (GET lê, POST cria, PUT substitui, DELETE remove), códigos de status corretos (201 com `Location`, 204, 400, 401, 403, 404, 405 com `Allow`, 409, 415), JSON e links HATEOAS nas respostas.

* **P: Onde estão os relacionamentos 1:1 e 1:N?**  
  **R:** Cada `Reserva` tem um `Hospede` titular (1:1, `/reservas/{id}/hospede`) e vários `ItemServico` (1:N, `/reservas/{id}/servicos`). Um hóspede tem várias reservas (1:N, `/hospedes/{id}/reservas`).

* **P: O que é Calistenia de Objetos no projeto?**  
  **R:** O `Periodo` envolve as duas datas num objeto de valor que nunca fica inválido, com a saída sempre depois da entrada, e calcula as `noites()`. O `RegistroAuditoria` é uma coleção de primeira classe: a lista de eventos fica encapsulada, com regra de capacidade.

* **P: Como os testes funcionam sem banco?**  
  **R:** Graças ao DIP, o `ReservaService` recebe interfaces. Nos testes, passo `ReservaRepositorioEmMemoria` e `HospedeRepositorioEmMemoria` (pasta `suporte`), e o teste roda rápido e isolado.

---

## 6. Plano B

* **O Render não acordou:** rode localmente com `mvn compile exec:java` e use `B=http://localhost:8080` nos mesmos comandos.
* **Sem internet:** mostre o código na IDE, os diagramas em `docs/uml` e o `mvn test`. Os testes da API (`ApiRestTest`) cobrem os mesmos códigos HTTP da demonstração.
