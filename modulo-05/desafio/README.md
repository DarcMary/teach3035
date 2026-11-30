# Sistema de Controle de Cursos

Aplicação Java de console para cadastrar, listar e consultar alunos e cursos, realizar matrículas e listar as matrículas com os nomes do aluno e do curso. Também permite editar e excluir alunos e cursos e cancelar matrículas. A busca por aluno usa o e-mail completo e a busca por curso aceita parte do nome. Ambas ignoram diferenças entre maiúsculas e minúsculas.

Cada matrícula tem duas relações JPA `ManyToOne`, uma com o aluno e outra com o curso. O banco impede duas matrículas do mesmo aluno no mesmo curso. A data da matrícula é preenchida no cadastro.

## Regras

- E-mail de aluno e nome de curso não se repetem, sem diferenciar maiúsculas.
- A carga horária é positiva. A data de nascimento não pode estar no futuro nem passar de 120 anos.
- Aluno ou curso com matrículas só pode ser excluído depois do cancelamento delas.
- As listagens mostram 10 registros por vez.

O código está dividido em `model`, `repository`, `service` (regras) e `ui` (console).

## Relatório de engajamento

A opção 9 mostra, por curso, o total de alunos matriculados, a média das idades em anos completos e o número de matrículas nos últimos 30 dias, incluindo hoje. Cursos sem matrículas aparecem com totais zerados e sem média de idade.

## Executar

Instale Java 21 e Docker com Compose. O Maven Wrapper (`./mvnw`, ou `mvnw.cmd` no Windows) baixa o Maven na primeira execução. Execute os comandos na pasta deste projeto.

```sh
export DB_PASSWORD='escolha-uma-senha-local'
docker compose up -d
./mvnw spring-boot:run
```

A aplicação cria as tabelas no PostgreSQL no primeiro acesso e mantém os dados no volume do Compose. Para conectar a uma instância existente, configure `DB_URL` e `DB_USER` junto com `DB_PASSWORD`. O menu mostra os IDs dos alunos e cursos para usar na matrícula. Informe as datas de nascimento no formato `AAAA-MM-DD`.

Os logs ficam desligados para não se misturarem ao menu; use `LOG_LEVEL=info` para vê-los.

As tabelas são geradas pelo JPA (`ddl-auto=update`), que nem sempre acrescenta restrições novas a um banco já existente.

## Testar

Os testes de integração criam um PostgreSQL descartável com Testcontainers. Basta o Docker estar em execução; o banco da aplicação não é usado.

```sh
./mvnw test
```
