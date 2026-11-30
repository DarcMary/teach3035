# Sistema de Controle de Cursos

Aplicação Java de console para cadastrar, listar e consultar alunos e cursos, realizar matrículas e listar as matrículas com os nomes do aluno e do curso. A busca por aluno usa o e-mail completo e a busca por curso aceita parte do nome. Ambas ignoram diferenças entre maiúsculas e minúsculas.

Cada matrícula tem duas relações JPA `ManyToOne`, uma com o aluno e outra com o curso. O banco impede duas matrículas do mesmo aluno no mesmo curso. A data da matrícula é preenchida no cadastro.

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

## Testar

Os testes de integração usam um banco PostgreSQL dedicado e recriam as tabelas mapeadas a cada execução. Com o contêiner em execução, crie o banco de testes uma vez.

```sh
docker compose exec -T postgres createdb -U course_control course_control_test
./mvnw test
```

`TEST_DB_URL` permite indicar outro banco de testes dedicado. Os testes reutilizam `DB_USER` e `DB_PASSWORD`.
