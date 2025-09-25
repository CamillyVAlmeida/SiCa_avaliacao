# Sistema de Compartilhamento de Arquivos (SiCA)

## Descrição

O SiCA (Sistema de Compartilhamento de Arquivos) é uma aplicação Java que permite o compartilhamento de arquivos entre clientes e servidor através de sockets TCP. O sistema implementa um protocolo de comunicação robusto para transferência segura de arquivos.

## Funcionalidades

### Servidor
- **Receber arquivos**: Aceita uploads de arquivos enviados pelos clientes
- **Listar arquivos**: Fornece lista completa de arquivos disponíveis
- **Enviar arquivos**: Permite download de arquivos solicitados pelos clientes
- **Múltiplas conexões**: Suporta múltiplos clientes simultaneamente
- **Gerenciamento de diretório**: Organiza arquivos em diretório dedicado

### Cliente
- **Upload de arquivos**: Envia arquivos para o servidor
- **Listagem de arquivos**: Visualiza arquivos disponíveis no servidor
- **Download de arquivos**: Baixa arquivos do servidor
- **Interface interativa**: Menu de comandos fácil de usar
- **Indicador de progresso**: Mostra progresso durante downloads

## Arquitetura

### Estrutura do Projeto
```
src/main/java/com/sica/
├── server/
│   └── FileServer.java          # Servidor principal
└── client/
    └── FileClient.java          # Cliente principal
```

### Protocolo de Comunicação

O sistema utiliza um protocolo baseado em texto para comandos e binário para transferência de arquivos:

#### Comandos Suportados
- `UPLOAD` - Upload de arquivo
- `LIST` - Listagem de arquivos
- `DOWNLOAD` - Download de arquivo
- `EXIT` - Encerrar conexão

#### Fluxo de Upload
1. Cliente envia comando `UPLOAD`
2. Cliente envia nome do arquivo
3. Cliente envia tamanho do arquivo (em bytes)
4. Cliente envia conteúdo do arquivo (binário)
5. Servidor confirma recebimento

#### Fluxo de Listagem
1. Cliente envia comando `LIST`
2. Servidor envia número de arquivos
3. Servidor envia lista de arquivos (nome + tamanho)

#### Fluxo de Download
1. Cliente envia comando `DOWNLOAD`
2. Cliente envia nome do arquivo
3. Servidor verifica existência do arquivo
4. Se existe: servidor envia tamanho + conteúdo
5. Se não existe: servidor envia mensagem de erro

## Como Usar

### Pré-requisitos
- Java 8 ou superior
- Terminal/linha de comando

### Compilação

1. Navegue até o diretório do projeto:
```bash
cd forum_avaliativo
```

2. Compile os arquivos Java:
```bash
javac -d . src/main/java/com/sica/server/FileServer.java
javac -d . src/main/java/com/sica/client/FileClient.java
```

### Execução

#### 1. Iniciar o Servidor

Em um terminal, execute:
```bash
java com.sica.server.FileServer
```

O servidor será iniciado na porta 12345 e criará automaticamente o diretório `server_files` para armazenar os arquivos.

**Saída esperada:**
```
=== SERVIDOR SiCA INICIADO ===
Porta: 12345
Diretório de arquivos: server_files
Aguardando conexões...
```

#### 2. Iniciar o Cliente

Em outro terminal, execute:
```bash
java com.sica.client.FileClient
```

O cliente se conectará automaticamente ao servidor e criará o diretório `client_downloads` para arquivos baixados.

**Saída esperada:**
```
=== CLIENTE SiCA CONECTADO ===
Servidor: localhost:12345
Diretório de downloads: client_downloads
Digite 'help' para ver os comandos disponíveis

SiCA>
```

### Comandos do Cliente

#### Upload de Arquivo
```
SiCA> upload
Digite o caminho do arquivo para upload: C:\Users\Usuario\Documentos\arquivo.txt
Enviando arquivo: arquivo.txt (1024 bytes)
Resposta do servidor: SUCESSO: Arquivo arquivo.txt enviado com sucesso!
```

#### Listar Arquivos
```
SiCA> list
Solicitando lista de arquivos...

=== ARQUIVOS DISPONÍVEIS NO SERVIDOR ===
Nº   Nome do Arquivo                Tamanho
------------------------------------------------
1    arquivo.txt (1024 bytes)
2    documento.pdf (2048576 bytes)
------------------------------------------------
Total: 2 arquivo(s)
```

#### Download de Arquivo
```
SiCA> download
Digite o nome do arquivo para download: arquivo.txt
Solicitando download: arquivo.txt
Recebendo arquivo: arquivo.txt (1024 bytes)
Progresso: 100% (1024/1024 bytes)
Arquivo baixado com sucesso: client_downloads\arquivo.txt
```

#### Ajuda
```
SiCA> help

=== COMANDOS DISPONÍVEIS ===
upload   - Enviar um arquivo para o servidor
list     - Listar arquivos disponíveis no servidor
download - Baixar um arquivo do servidor
help     - Mostrar esta ajuda
exit     - Sair do cliente
quit     - Sair do cliente
=============================
```

#### Sair
```
SiCA> exit
Desconectado do servidor.
Cliente encerrado.
```

## Características Técnicas

### Servidor
- **Porta**: 12345 (configurável)
- **Protocolo**: TCP
- **Threading**: Suporte a múltiplas conexões simultâneas
- **Diretório**: `server_files/` (criado automaticamente)
- **Buffer**: 4KB para transferência de arquivos

### Cliente
- **Host**: localhost (configurável)
- **Diretório**: `client_downloads/` (criado automaticamente)
- **Interface**: Linha de comando interativa
- **Progresso**: Indicador visual durante downloads

### Tratamento de Erros
- Verificação de existência de arquivos
- Validação de tamanhos de arquivo
- Tratamento de conexões perdidas
- Mensagens de erro descritivas

### Segurança
- Validação de caminhos de arquivo
- Verificação de tipos de arquivo
- Controle de acesso a diretórios

## Exemplo de Uso Completo

1. **Inicie o servidor** em um terminal
2. **Inicie o cliente** em outro terminal
3. **Faça upload** de alguns arquivos:
   ```
   SiCA> upload
   Digite o caminho do arquivo para upload: C:\temp\foto.jpg
   ```
4. **Liste os arquivos** disponíveis:
   ```
   SiCA> list
   ```
5. **Baixe um arquivo**:
   ```
   SiCA> download
   Digite o nome do arquivo para download: foto.jpg
   ```
6. **Saia do cliente**:
   ```
   SiCA> exit
   ```

## Estrutura de Diretórios

Após executar o sistema, a seguinte estrutura será criada:

```
forum_avaliativo/
├── server_files/          # Arquivos do servidor (criado automaticamente)
│   ├── arquivo1.txt
│   └── arquivo2.pdf
├── client_downloads/      # Downloads do cliente (criado automaticamente)
│   └── arquivo_baixado.txt
└── src/main/java/com/sica/
    ├── server/
    │   └── FileServer.java
    └── client/
        └── FileClient.java
```

## Solução de Problemas

### Erro de Conexão
```
Erro ao conectar ao servidor: Connection refused
```
**Solução**: Certifique-se de que o servidor está rodando antes de iniciar o cliente.

### Arquivo Não Encontrado
```
Arquivo não encontrado: C:\caminho\inexistente.txt
```
**Solução**: Verifique se o caminho do arquivo está correto e se o arquivo existe.

### Erro de Permissão
```
Erro ao criar diretório de arquivos: Access denied
```
**Solução**: Execute com permissões adequadas ou escolha um diretório com permissão de escrita.

## Desenvolvimento

### Extensões Possíveis
- Interface gráfica (GUI)
- Autenticação de usuários
- Criptografia de arquivos
- Compressão de dados
- Logs detalhados
- Configuração via arquivo
- Suporte a diretórios
- Sincronização automática

### Melhorias de Performance
- Pool de threads para o servidor
- Cache de arquivos frequentes
- Compressão de dados
- Transferência em chunks otimizados

## Licença

Este projeto foi desenvolvido para fins educacionais e de avaliação acadêmica.
