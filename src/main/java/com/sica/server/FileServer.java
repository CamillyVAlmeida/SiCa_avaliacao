package com.sica.server;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/**
 * Servidor do Sistema de Compartilhamento de Arquivos (SiCA)
 * 
 * Este servidor gerencia o compartilhamento de arquivos entre clientes,
 * permitindo upload, download e listagem de arquivos através de sockets TCP.
 * 
 * Funcionalidades:
 * - Receber arquivos enviados pelos clientes
 * - Listar todos os arquivos disponíveis
 * - Enviar arquivos solicitados pelos clientes
 * - Gerenciar múltiplas conexões simultâneas
 * 
 * @author Sistema SiCA
 * @version 1.0
 */
public class FileServer {
    
    private static final int PORT = 12347;
    private static final String FILES_DIRECTORY = "server_files";
    private ServerSocket serverSocket;
    private boolean running;
    
    /**
     * Construtor do servidor
     * Inicializa o diretório de arquivos se não existir
     */
    public FileServer() {
        try {
            // Cria o diretório de arquivos se não existir
            Path filesPath = Paths.get(FILES_DIRECTORY);
            if (!Files.exists(filesPath)) {
                Files.createDirectories(filesPath);
                System.out.println("Diretório de arquivos criado: " + FILES_DIRECTORY);
            }
        } catch (IOException e) {
            System.err.println("Erro ao criar diretório de arquivos: " + e.getMessage());
        }
    }
    
    /**
     * Inicia o servidor e fica aguardando conexões de clientes
     * 
     * Este método cria um ServerSocket na porta especificada e entra em um loop
     * infinito aguardando conexões. Para cada nova conexão, cria uma nova thread
     * para processar as requisições do cliente, permitindo múltiplas conexões
     * simultâneas.
     */
    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            running = true;
            
            System.out.println("=== SERVIDOR SiCA INICIADO ===");
            System.out.println("Porta: " + PORT);
            System.out.println("Diretório de arquivos: " + FILES_DIRECTORY);
            System.out.println("Aguardando conexões...\n");
            
            while (running) {
                try {
                    // Aguarda uma nova conexão
                    Socket clientSocket = serverSocket.accept();
                    
                    // Cria uma nova thread para processar o cliente
                    ClientHandler clientHandler = new ClientHandler(clientSocket);
                    Thread clientThread = new Thread(clientHandler);
                    clientThread.start();
                    
                    System.out.println("Nova conexão estabelecida: " + 
                        clientSocket.getInetAddress().getHostAddress());
                    
                } catch (IOException e) {
                    if (running) {
                        System.err.println("Erro ao aceitar conexão: " + e.getMessage());
                    }
                }
            }
            
        } catch (IOException e) {
            System.err.println("Erro ao iniciar servidor: " + e.getMessage());
        }
    }
    
    /**
     * Para o servidor e fecha todas as conexões
     */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            System.out.println("Servidor parado.");
        } catch (IOException e) {
            System.err.println("Erro ao parar servidor: " + e.getMessage());
        }
    }
    
    /**
     * Método principal para iniciar o servidor
     * 
     * @param args argumentos da linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        FileServer server = new FileServer();
        
        // Adiciona um shutdown hook para parar o servidor graciosamente
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nParando servidor...");
            server.stop();
        }));
        
        server.start();
    }
    
    /**
     * Classe interna para processar requisições de cada cliente
     * 
     * Cada instância desta classe é executada em uma thread separada,
     * permitindo que o servidor atenda múltiplos clientes simultaneamente.
     */
    private class ClientHandler implements Runnable {
        private Socket clientSocket;
        private BufferedReader reader;
        private PrintWriter writer;
        
        /**
         * Construtor do handler do cliente
         * 
         * @param socket socket da conexão com o cliente
         */
        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }
        
        /**
         * Método principal que processa as requisições do cliente
         * 
         * Este método fica em loop processando comandos enviados pelo cliente
         * até que a conexão seja encerrada. Os comandos suportados são:
         * - UPLOAD: para enviar um arquivo
         * - LIST: para listar arquivos disponíveis
         * - DOWNLOAD: para baixar um arquivo
         * - EXIT: para encerrar a conexão
         */
        @Override
        public void run() {
            try {
                // Configura streams de entrada e saída
                reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                writer = new PrintWriter(clientSocket.getOutputStream(), true);
                
                System.out.println("Cliente conectado: " + clientSocket.getInetAddress());
                
                String command;
                while ((command = reader.readLine()) != null) {
                    System.out.println("Comando recebido: " + command);
                    
                    switch (command.toUpperCase()) {
                        case "UPLOAD":
                            handleUpload();
                            break;
                        case "LIST":
                            handleList();
                            break;
                        case "DOWNLOAD":
                            handleDownload();
                            break;
                        case "EXIT":
                            System.out.println("Cliente desconectado: " + clientSocket.getInetAddress());
                            return;
                        default:
                            writer.println("ERRO: Comando inválido");
                            break;
                    }
                }
                
            } catch (IOException e) {
                System.err.println("Erro na comunicação com cliente: " + e.getMessage());
            } finally {
                closeConnection();
            }
        }
        
        /**
         * Processa o upload de um arquivo enviado pelo cliente
         * 
         * O protocolo de upload funciona da seguinte forma:
         * 1. Cliente envia comando "UPLOAD"
         * 2. Cliente envia nome do arquivo
         * 3. Cliente envia tamanho do arquivo
         * 4. Cliente envia conteúdo do arquivo em bytes
         * 5. Servidor salva o arquivo e confirma o recebimento
         */
        private void handleUpload() {
            try {
                // Recebe o nome do arquivo
                String fileName = reader.readLine();
                if (fileName == null) return;
                
                // Recebe o tamanho do arquivo
                long fileSize = Long.parseLong(reader.readLine());
                
                System.out.println("Recebendo arquivo: " + fileName + " (" + fileSize + " bytes)");
                
                // Cria o caminho completo do arquivo
                Path filePath = Paths.get(FILES_DIRECTORY, fileName);
                
                // Recebe e salva o arquivo
                try (FileOutputStream fos = new FileOutputStream(filePath.toFile());
                     BufferedOutputStream bos = new BufferedOutputStream(fos)) {
                    
                    byte[] buffer = new byte[4096];
                    long bytesReceived = 0;
                    
                    while (bytesReceived < fileSize) {
                        int bytesRead = clientSocket.getInputStream().read(buffer);
                        if (bytesRead == -1) break;
                        
                        bos.write(buffer, 0, bytesRead);
                        bytesReceived += bytesRead;
                    }
                    
                    bos.flush();
                }
                
                System.out.println("Arquivo salvo com sucesso: " + fileName);
                writer.println("SUCESSO: Arquivo " + fileName + " enviado com sucesso!");
                
            } catch (IOException | NumberFormatException e) {
                System.err.println("Erro no upload: " + e.getMessage());
                writer.println("ERRO: Falha no upload do arquivo");
            }
        }
        
        /**
         * Processa a listagem de arquivos disponíveis no servidor
         * 
         * Envia para o cliente uma lista de todos os arquivos presentes
         * no diretório do servidor, incluindo nome e tamanho de cada arquivo.
         */
        private void handleList() {
            try {
                Path filesPath = Paths.get(FILES_DIRECTORY);
                
                if (!Files.exists(filesPath)) {
                    writer.println("ERRO: Diretório de arquivos não encontrado");
                    return;
                }
                
                List<String> fileList = new ArrayList<>();
                
                // Lista todos os arquivos no diretório
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(filesPath)) {
                    for (Path file : stream) {
                        if (Files.isRegularFile(file)) {
                            try {
                                long size = Files.size(file);
                                fileList.add(file.getFileName().toString() + " (" + size + " bytes)");
                            } catch (IOException e) {
                                fileList.add(file.getFileName().toString() + " (erro ao obter tamanho)");
                            }
                        }
                    }
                }
                
                // Envia o número de arquivos
                writer.println(fileList.size());
                
                // Envia cada arquivo
                for (String file : fileList) {
                    writer.println(file);
                }
                
                System.out.println("Lista de arquivos enviada (" + fileList.size() + " arquivos)");
                
            } catch (IOException e) {
                System.err.println("Erro ao listar arquivos: " + e.getMessage());
                writer.println("ERRO: Falha ao listar arquivos");
            }
        }
        
        /**
         * Processa o download de um arquivo solicitado pelo cliente
         * 
         * O protocolo de download funciona da seguinte forma:
         * 1. Cliente envia comando "DOWNLOAD"
         * 2. Cliente envia nome do arquivo desejado
         * 3. Servidor verifica se o arquivo existe
         * 4. Se existe, servidor envia tamanho e conteúdo do arquivo
         * 5. Se não existe, servidor envia mensagem de erro
         */
        private void handleDownload() {
            try {
                // Recebe o nome do arquivo
                String fileName = reader.readLine();
                if (fileName == null) return;
                
                Path filePath = Paths.get(FILES_DIRECTORY, fileName);
                
                if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                    writer.println("ERRO: Arquivo não encontrado");
                    System.out.println("Arquivo não encontrado: " + fileName);
                    return;
                }
                
                long fileSize = Files.size(filePath);
                System.out.println("Enviando arquivo: " + fileName + " (" + fileSize + " bytes)");
                
                // Envia o tamanho do arquivo
                writer.println(fileSize);
                
                // Envia o conteúdo do arquivo
                try (FileInputStream fis = new FileInputStream(filePath.toFile());
                     BufferedInputStream bis = new BufferedInputStream(fis)) {
                    
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    
                    while ((bytesRead = bis.read(buffer)) != -1) {
                        clientSocket.getOutputStream().write(buffer, 0, bytesRead);
                    }
                    
                    clientSocket.getOutputStream().flush();
                }
                
                System.out.println("Arquivo enviado com sucesso: " + fileName);
                
            } catch (IOException e) {
                System.err.println("Erro no download: " + e.getMessage());
                writer.println("ERRO: Falha no download do arquivo");
            }
        }
        
        /**
         * Fecha a conexão com o cliente e libera recursos
         */
        private void closeConnection() {
            try {
                if (reader != null) reader.close();
                if (writer != null) writer.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                System.err.println("Erro ao fechar conexão: " + e.getMessage());
            }
        }
    }
}
