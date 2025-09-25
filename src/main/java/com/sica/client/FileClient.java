package com.sica.client;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/**
 * Cliente do Sistema de Compartilhamento de Arquivos (SiCA)
 * 
 * Este cliente permite conectar-se ao servidor SiCA e realizar operações
 * de upload, download e listagem de arquivos através de sockets TCP.
 * 
 * Funcionalidades:
 * - Conectar ao servidor
 * - Enviar arquivos para o servidor
 * - Listar arquivos disponíveis no servidor
 * - Baixar arquivos do servidor
 * - Interface de linha de comando para interação
 * 
 * @author Sistema SiCA
 * @version 1.0
 */
public class FileClient {
    
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12347;
    private static final String DOWNLOAD_DIRECTORY = "client_downloads";
    
    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private Scanner scanner;
    private boolean connected;
    
    /**
     * Construtor do cliente
     * Inicializa o diretório de downloads se não existir
     */
    public FileClient() {
        try {
            // Cria o diretório de downloads se não existir
            Path downloadPath = Paths.get(DOWNLOAD_DIRECTORY);
            if (!Files.exists(downloadPath)) {
                Files.createDirectories(downloadPath);
                System.out.println("Diretório de downloads criado: " + DOWNLOAD_DIRECTORY);
            }
        } catch (IOException e) {
            System.err.println("Erro ao criar diretório de downloads: " + e.getMessage());
        }
        
        scanner = new Scanner(System.in);
    }
    
    /**
     * Conecta ao servidor SiCA
     * 
     * Estabelece uma conexão TCP com o servidor e configura os streams
     * de entrada e saída para comunicação. Retorna true se a conexão
     * foi estabelecida com sucesso, false caso contrário.
     * 
     * @return true se conectado com sucesso, false caso contrário
     */
    public boolean connect() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
            connected = true;
            
            System.out.println("=== CLIENTE SiCA CONECTADO ===");
            System.out.println("Servidor: " + SERVER_HOST + ":" + SERVER_PORT);
            System.out.println("Diretório de downloads: " + DOWNLOAD_DIRECTORY);
            System.out.println("Digite 'help' para ver os comandos disponíveis\n");
            
            return true;
            
        } catch (IOException e) {
            System.err.println("Erro ao conectar ao servidor: " + e.getMessage());
            System.err.println("Certifique-se de que o servidor está rodando na porta " + SERVER_PORT);
            return false;
        }
    }
    
    /**
     * Desconecta do servidor e libera recursos
     */
    public void disconnect() {
        connected = false;
        try {
            if (writer != null) {
                writer.println("EXIT");
            }
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null) socket.close();
            System.out.println("Desconectado do servidor.");
        } catch (IOException e) {
            System.err.println("Erro ao desconectar: " + e.getMessage());
        }
    }
    
    /**
     * Loop principal do cliente - processa comandos do usuário
     * 
     * Este método fica em loop processando comandos digitados pelo usuário
     * até que seja digitado 'exit' ou 'quit'. Os comandos suportados são:
     * - upload: para enviar um arquivo
     * - list: para listar arquivos do servidor
     * - download: para baixar um arquivo
     * - help: para mostrar ajuda
     * - exit/quit: para sair
     */
    public void run() {
        if (!connected) {
            System.err.println("Cliente não está conectado ao servidor!");
            return;
        }
        
        String command;
        while (connected) {
            System.out.print("SiCA> ");
            command = scanner.nextLine().trim();
            
            if (command.isEmpty()) continue;
            
            switch (command.toLowerCase()) {
                case "upload":
                    uploadFile();
                    break;
                case "list":
                    listFiles();
                    break;
                case "download":
                    downloadFile();
                    break;
                case "help":
                    showHelp();
                    break;
                case "exit":
                case "quit":
                    disconnect();
                    return;
                default:
                    System.out.println("Comando inválido. Digite 'help' para ver os comandos disponíveis.");
                    break;
            }
        }
    }
    
    /**
     * Envia um arquivo para o servidor
     * 
     * Solicita ao usuário o caminho do arquivo a ser enviado, verifica
     * se o arquivo existe e, em seguida, envia o arquivo para o servidor
     * seguindo o protocolo estabelecido.
     */
    private void uploadFile() {
        try {
            System.out.print("Digite o caminho do arquivo para upload: ");
            String filePath = scanner.nextLine().trim();
            
            if (filePath.isEmpty()) {
                System.out.println("Caminho do arquivo não pode estar vazio.");
                return;
            }
            
            Path path = Paths.get(filePath);
            
            if (!Files.exists(path)) {
                System.out.println("Arquivo não encontrado: " + filePath);
                return;
            }
            
            if (!Files.isRegularFile(path)) {
                System.out.println("Caminho não é um arquivo válido: " + filePath);
                return;
            }
            
            long fileSize = Files.size(path);
            String fileName = path.getFileName().toString();
            
            System.out.println("Enviando arquivo: " + fileName + " (" + fileSize + " bytes)");
            
            // Envia comando de upload
            writer.println("UPLOAD");
            
            // Envia nome do arquivo
            writer.println(fileName);
            
            // Envia tamanho do arquivo
            writer.println(fileSize);
            
            // Envia conteúdo do arquivo
            try (FileInputStream fis = new FileInputStream(path.toFile());
                 BufferedInputStream bis = new BufferedInputStream(fis)) {
                
                byte[] buffer = new byte[4096];
                int bytesRead;
                
                while ((bytesRead = bis.read(buffer)) != -1) {
                    socket.getOutputStream().write(buffer, 0, bytesRead);
                }
                
                socket.getOutputStream().flush();
            }
            
            // Aguarda resposta do servidor
            String response = reader.readLine();
            System.out.println("Resposta do servidor: " + response);
            
        } catch (IOException e) {
            System.err.println("Erro no upload: " + e.getMessage());
        }
    }
    
    /**
     * Lista todos os arquivos disponíveis no servidor
     * 
     * Envia comando para o servidor listar todos os arquivos disponíveis
     * e exibe a lista formatada para o usuário.
     */
    private void listFiles() {
        try {
            System.out.println("Solicitando lista de arquivos...");
            
            // Envia comando de listagem
            writer.println("LIST");
            
            // Recebe número de arquivos
            String countStr = reader.readLine();
            if (countStr == null) {
                System.out.println("Erro: Resposta inválida do servidor");
                return;
            }
            
            try {
                int fileCount = Integer.parseInt(countStr);
                
                if (fileCount == 0) {
                    System.out.println("Nenhum arquivo encontrado no servidor.");
                    return;
                }
                
                System.out.println("\n=== ARQUIVOS DISPONÍVEIS NO SERVIDOR ===");
                System.out.printf("%-4s %-30s %s%n", "Nº", "Nome do Arquivo", "Tamanho");
                System.out.println("------------------------------------------------");
                
                // Recebe cada arquivo
                for (int i = 1; i <= fileCount; i++) {
                    String fileInfo = reader.readLine();
                    if (fileInfo != null) {
                        System.out.printf("%-4d %s%n", i, fileInfo);
                    }
                }
                
                System.out.println("------------------------------------------------");
                System.out.println("Total: " + fileCount + " arquivo(s)\n");
                
            } catch (NumberFormatException e) {
                System.out.println("Erro: Resposta inválida do servidor - " + countStr);
            }
            
        } catch (IOException e) {
            System.err.println("Erro ao listar arquivos: " + e.getMessage());
        }
    }
    
    /**
     * Baixa um arquivo do servidor
     * 
     * Solicita ao usuário o nome do arquivo a ser baixado, envia a
     * requisição para o servidor e salva o arquivo no diretório de
     * downloads local.
     */
    private void downloadFile() {
        try {
            System.out.print("Digite o nome do arquivo para download: ");
            String fileName = scanner.nextLine().trim();
            
            if (fileName.isEmpty()) {
                System.out.println("Nome do arquivo não pode estar vazio.");
                return;
            }
            
            System.out.println("Solicitando download: " + fileName);
            
            // Envia comando de download
            writer.println("DOWNLOAD");
            
            // Envia nome do arquivo
            writer.println(fileName);
            
            // Recebe resposta do servidor
            String response = reader.readLine();
            
            if (response.startsWith("ERRO")) {
                System.out.println("Erro do servidor: " + response);
                return;
            }
            
            try {
                long fileSize = Long.parseLong(response);
                System.out.println("Recebendo arquivo: " + fileName + " (" + fileSize + " bytes)");
                
                // Cria o caminho de destino
                Path downloadPath = Paths.get(DOWNLOAD_DIRECTORY, fileName);
                
                // Recebe e salva o arquivo
                try (FileOutputStream fos = new FileOutputStream(downloadPath.toFile());
                     BufferedOutputStream bos = new BufferedOutputStream(fos)) {
                    
                    byte[] buffer = new byte[4096];
                    long bytesReceived = 0;
                    
                    while (bytesReceived < fileSize) {
                        int bytesRead = socket.getInputStream().read(buffer);
                        if (bytesRead == -1) break;
                        
                        bos.write(buffer, 0, bytesRead);
                        bytesReceived += bytesRead;
                        
                        // Mostra progresso
                        if (fileSize > 0) {
                            int progress = (int) ((bytesReceived * 100) / fileSize);
                            System.out.print("\rProgresso: " + progress + "% (" + 
                                bytesReceived + "/" + fileSize + " bytes)");
                        }
                    }
                    
                    bos.flush();
                    System.out.println("\nArquivo baixado com sucesso: " + downloadPath);
                }
                
            } catch (NumberFormatException e) {
                System.out.println("Erro: Resposta inválida do servidor - " + response);
            }
            
        } catch (IOException e) {
            System.err.println("Erro no download: " + e.getMessage());
        }
    }
    
    /**
     * Exibe a ajuda com os comandos disponíveis
     */
    private void showHelp() {
        System.out.println("\n=== COMANDOS DISPONÍVEIS ===");
        System.out.println("upload   - Enviar um arquivo para o servidor");
        System.out.println("list     - Listar arquivos disponíveis no servidor");
        System.out.println("download - Baixar um arquivo do servidor");
        System.out.println("help     - Mostrar esta ajuda");
        System.out.println("exit     - Sair do cliente");
        System.out.println("quit     - Sair do cliente");
        System.out.println("=============================\n");
    }
    
    /**
     * Método principal para iniciar o cliente
     * 
     * @param args argumentos da linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        FileClient client = new FileClient();
        
        // Tenta conectar ao servidor
        if (client.connect()) {
            try {
                client.run();
            } finally {
                client.disconnect();
            }
        } else {
            System.err.println("Não foi possível conectar ao servidor.");
            System.err.println("Certifique-se de que o servidor está rodando.");
        }
        
        System.out.println("Cliente encerrado.");
    }
}
