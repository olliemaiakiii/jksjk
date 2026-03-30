package main;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.net.*;
import java.io.*;
import java.security.*;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.Base64;
import java.util.concurrent.*;

/**
 * VPN Client Application
 * Simulates a VPN tunnel using TCP sockets with AES-256 encryption.
 * For educational purposes — demonstrates VPN concepts in Java.
 */
public class VPNApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            VPNFrame frame = new VPNFrame();
            frame.setVisible(true);
        });
    }
}

// ─── GUI Frame ────────────────────────────────────────────────────────────────

class VPNFrame extends JFrame {
    private VPNClient vpnClient;
    private VPNServer vpnServer;
    private ExecutorService executor = Executors.newCachedThreadPool();

    // UI Components
    private JLabel statusLabel;
    private JLabel ipLabel;
    private JButton connectButton;
    private JTextField serverField;
    private JTextField portField;
    private JPasswordField passwordField;
    private JTextArea logArea;
    private JPanel statusPanel;
    private Timer pingTimer;
    private JLabel pingLabel;
    private JComboBox<String> protocolBox;

    private boolean connected = false;

    public VPNFrame() {
        setTitle("SecureVPN — Java Edition");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 560);
        setLocationRelativeTo(null);
        setResizable(false);

        initComponents();
        applyTheme();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // ── TOP HEADER ──
        JPanel header = new JPanel(new BorderLayout());
        header.setPreferredSize(new Dimension(700, 70));
        header.setBorder(BorderFactory.createEmptyBorder(15, 25, 15, 25));

        JLabel title = new JLabel("🔒 SecureVPN");
        title.setFont(new Font("Monospaced", Font.BOLD, 22));

        statusLabel = new JLabel("● Desconectado");
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 13));

        header.add(title, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── CENTER PANEL ──
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(BorderFactory.createEmptyBorder(10, 25, 10, 25));

        // Connection Card
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createTitledBorder("Configuração de Conexão"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Server
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(new JLabel("Servidor:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        serverField = new JTextField("127.0.0.1", 20);
        card.add(serverField, gbc);

        // Port
        gbc.gridx = 2; gbc.weightx = 0;
        card.add(new JLabel("Porta:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.3;
        portField = new JTextField("8443", 6);
        card.add(portField, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        card.add(new JLabel("Senha:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        passwordField = new JPasswordField("vpn-secret-key", 20);
        card.add(passwordField, gbc);

        // Protocol
        gbc.gridx = 2; gbc.weightx = 0;
        card.add(new JLabel("Protocolo:"), gbc);
        gbc.gridx = 3;
        protocolBox = new JComboBox<>(new String[]{"AES-256", "AES-128"});
        card.add(protocolBox, gbc);

        center.add(card);
        center.add(Box.createVerticalStrut(10));

        // Status bar
        statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        statusPanel.setBorder(BorderFactory.createTitledBorder("Status da Conexão"));

        ipLabel = new JLabel("IP Virtual: —");
        ipLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        pingLabel = new JLabel("Ping: — ms");
        pingLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JLabel encLabel = new JLabel("Criptografia: AES-256-CBC");
        encLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));

        statusPanel.add(ipLabel);
        statusPanel.add(new JSeparator(SwingConstants.VERTICAL));
        statusPanel.add(pingLabel);
        statusPanel.add(new JSeparator(SwingConstants.VERTICAL));
        statusPanel.add(encLabel);

        center.add(statusPanel);
        center.add(Box.createVerticalStrut(10));

        // Log area
        logArea = new JTextArea(9, 60);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setMargin(new Insets(8, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createTitledBorder("Log de Eventos"));
        center.add(scroll);

        add(center, BorderLayout.CENTER);

        // ── BOTTOM BUTTONS ──
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 12));

        JButton startServerBtn = new JButton("▶ Iniciar Servidor");
        startServerBtn.addActionListener(e -> startServer());

        connectButton = new JButton("⚡ Conectar");
        connectButton.addActionListener(e -> toggleConnection());

        JButton clearBtn = new JButton("🗑 Limpar Log");
        clearBtn.addActionListener(e -> logArea.setText(""));

        JButton sendTestBtn = new JButton("📨 Enviar Teste");
        sendTestBtn.addActionListener(e -> sendTestPacket());

        bottom.add(startServerBtn);
        bottom.add(connectButton);
        bottom.add(sendTestBtn);
        bottom.add(clearBtn);
        add(bottom, BorderLayout.SOUTH);

        log("Sistema VPN inicializado. Aguardando conexão...");
    }

    private void applyTheme() {
        Color bg = new Color(18, 20, 28);
        Color cardBg = new Color(26, 30, 42);
        Color accent = new Color(0, 200, 140);
        Color text = new Color(210, 220, 240);
        Color dim = new Color(120, 130, 160);

        getContentPane().setBackground(bg);

        // Apply dark theme recursively
        applyThemeToComponent(getContentPane(), bg, cardBg, text, accent);

        statusLabel.setForeground(dim);
        ipLabel.setForeground(accent);
        pingLabel.setForeground(new Color(80, 180, 255));
        logArea.setBackground(new Color(12, 14, 20));
        logArea.setForeground(new Color(140, 240, 160));
        logArea.setCaretColor(accent);

        connectButton.setBackground(accent);
        connectButton.setForeground(new Color(10, 10, 20));
        connectButton.setFont(new Font("Monospaced", Font.BOLD, 13));
        connectButton.setFocusPainted(false);
        connectButton.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
    }

    private void applyThemeToComponent(Component comp, Color bg, Color cardBg, Color text, Color accent) {
        comp.setBackground(bg);
        comp.setForeground(text);
        if (comp instanceof JPanel) {
            for (Component child : ((JPanel) comp).getComponents())
                applyThemeToComponent(child, cardBg, cardBg, text, accent);
        } else if (comp instanceof JScrollPane) {
            ((JScrollPane) comp).getViewport().setBackground(new Color(12, 14, 20));
        } else if (comp instanceof JTextField || comp instanceof JPasswordField) {
            comp.setBackground(new Color(35, 40, 58));
            comp.setForeground(text);
            ((JComponent) comp).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 70, 100)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
            ));
        } else if (comp instanceof JComboBox) {
            comp.setBackground(new Color(35, 40, 58));
            comp.setForeground(text);
        } else if (comp instanceof JButton && comp != connectButton) {
            comp.setBackground(new Color(40, 50, 70));
            comp.setForeground(text);
            ((JButton) comp).setFocusPainted(false);
            ((JButton) comp).setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        }
    }

    // ── ACTIONS ──────────────────────────────────────────────────────────────

    private void startServer() {
        if (vpnServer != null && vpnServer.isRunning()) {
            log("[SERVER] Servidor já está rodando.");
            return;
        }
        int port;
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { log("[ERRO] Porta inválida."); return; }

        String password = new String(passwordField.getPassword());
        vpnServer = new VPNServer(port, password, this::log);
        executor.submit(vpnServer);
        log("[SERVER] Servidor VPN iniciado na porta " + port);
    }

    private void toggleConnection() {
        if (!connected) connect();
        else disconnect();
    }

    private void connect() {
        String host = serverField.getText().trim();
        int port;
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { log("[ERRO] Porta inválida."); return; }

        String password = new String(passwordField.getPassword());
        vpnClient = new VPNClient(host, port, password, this::log);

        executor.submit(() -> {
            boolean ok = vpnClient.connect();
            SwingUtilities.invokeLater(() -> {
                if (ok) {
                    connected = true;
                    connectButton.setText("✖ Desconectar");
                    connectButton.setBackground(new Color(220, 60, 80));
                    statusLabel.setText("● Conectado");
                    statusLabel.setForeground(new Color(0, 220, 140));
                    ipLabel.setText("IP Virtual: 10.0.0." + (int)(Math.random()*200+10));
                    startPingTimer();
                } else {
                    log("[ERRO] Falha ao conectar.");
                }
            });
        });
    }

    private void disconnect() {
        if (vpnClient != null) vpnClient.disconnect();
        connected = false;
        connectButton.setText("⚡ Conectar");
        connectButton.setBackground(new Color(0, 200, 140));
        connectButton.setForeground(new Color(10, 10, 20));
        statusLabel.setText("● Desconectado");
        statusLabel.setForeground(new Color(120, 130, 160));
        ipLabel.setText("IP Virtual: —");
        pingLabel.setText("Ping: — ms");
        if (pingTimer != null) pingTimer.stop();
        log("[VPN] Desconectado do servidor.");
    }

    private void sendTestPacket() {
        if (!connected || vpnClient == null) {
            log("[AVISO] Conecte-se primeiro.");
            return;
        }
        executor.submit(() -> {
            String msg = "PING:" + System.currentTimeMillis();
            vpnClient.sendData(msg);
        });
    }

    private void startPingTimer() {
        pingTimer = new Timer(3000, e -> {
            if (connected && vpnClient != null) {
                long ping = vpnClient.measurePing();
                SwingUtilities.invokeLater(() -> pingLabel.setText("Ping: " + ping + " ms"));
            }
        });
        pingTimer.start();
    }

    void log(String message) {
        SwingUtilities.invokeLater(() -> {
            String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
            logArea.append("[" + time + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
}

// ─── VPN CLIENT ───────────────────────────────────────────────────────────────

class VPNClient {
    private final String host;
    private final int port;
    private final String password;
    private final java.util.function.Consumer<String> logger;

    private Socket socket;
    private DataOutputStream out;
    private DataInputStream in;
    private VPNCrypto crypto;
    private volatile boolean running = false;

    public VPNClient(String host, int port, String password, java.util.function.Consumer<String> logger) {
        this.host = host;
        this.port = port;
        this.password = password;
        this.logger = logger;
    }

    public boolean connect() {
        try {
            crypto = new VPNCrypto(password);
            logger.accept("[CLIENT] Conectando a " + host + ":" + port + "...");
            socket = new Socket(host, port);
            out = new DataOutputStream(socket.getOutputStream());
            in = new DataInputStream(socket.getInputStream());

            // Handshake: send encrypted hello
            String hello = "VPN_HELLO:" + System.currentTimeMillis();
            sendEncrypted(hello);

            // Receive ACK
            String ack = receiveDecrypted();
            if (ack != null && ack.startsWith("VPN_ACK")) {
                running = true;
                logger.accept("[CLIENT] ✅ Handshake bem-sucedido. Túnel estabelecido.");
                startReceiver();
                return true;
            } else {
                logger.accept("[CLIENT] ❌ Handshake falhou: " + ack);
                socket.close();
                return false;
            }
        } catch (Exception e) {
            logger.accept("[CLIENT] Erro: " + e.getMessage());
            return false;
        }
    }

    private void startReceiver() {
        Thread t = new Thread(() -> {
            while (running) {
                try {
                    String msg = receiveDecrypted();
                    if (msg != null) logger.accept("[RECEBIDO] " + msg);
                } catch (Exception e) {
                    if (running) logger.accept("[CLIENT] Conexão encerrada.");
                    running = false;
                    break;
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    public void sendData(String data) {
        try {
            sendEncrypted("DATA:" + data);
            logger.accept("[ENVIADO] " + data);
        } catch (Exception e) {
            logger.accept("[CLIENT] Erro ao enviar: " + e.getMessage());
        }
    }

    public long measurePing() {
        try {
            long start = System.currentTimeMillis();
            sendEncrypted("PING:" + start);
            return System.currentTimeMillis() - start;
        } catch (Exception e) {
            return -1;
        }
    }

    public void disconnect() {
        running = false;
        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {}
    }

    private void sendEncrypted(String msg) throws Exception {
        byte[] encrypted = crypto.encrypt(msg);
        out.writeInt(encrypted.length);
        out.write(encrypted);
        out.flush();
    }

    private String receiveDecrypted() throws Exception {
        int len = in.readInt();
        byte[] buf = new byte[len];
        in.readFully(buf);
        return crypto.decrypt(buf);
    }
}

// ─── VPN SERVER ───────────────────────────────────────────────────────────────

class VPNServer implements Runnable {
    private final int port;
    private final String password;
    private final java.util.function.Consumer<String> logger;
    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public VPNServer(int port, String password, java.util.function.Consumer<String> logger) {
        this.port = port;
        this.password = password;
        this.logger = logger;
    }

    public boolean isRunning() { return running; }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            logger.accept("[SERVER] Escutando conexões na porta " + port + "...");
            while (running) {
                Socket client = serverSocket.accept();
                logger.accept("[SERVER] Nova conexão de: " + client.getInetAddress().getHostAddress());
                new Thread(new ClientHandler(client, password, logger)).start();
            }
        } catch (Exception e) {
            if (running) logger.accept("[SERVER] Erro: " + e.getMessage());
        }
    }

    static class ClientHandler implements Runnable {
        private final Socket socket;
        private final String password;
        private final java.util.function.Consumer<String> logger;

        ClientHandler(Socket socket, String password, java.util.function.Consumer<String> logger) {
            this.socket = socket;
            this.password = password;
            this.logger = logger;
        }

        @Override
        public void run() {
            try {
                VPNCrypto crypto = new VPNCrypto(password);
                DataInputStream in = new DataInputStream(socket.getInputStream());
                DataOutputStream out = new DataOutputStream(socket.getOutputStream());

                // Handshake
                int len = in.readInt();
                byte[] buf = new byte[len];
                in.readFully(buf);
                String hello = crypto.decrypt(buf);

                if (hello != null && hello.startsWith("VPN_HELLO")) {
                    byte[] ack = crypto.encrypt("VPN_ACK:" + System.currentTimeMillis());
                    out.writeInt(ack.length);
                    out.write(ack);
                    out.flush();
                    logger.accept("[SERVER] Cliente autenticado ✅");
                } else {
                    logger.accept("[SERVER] Cliente rejeitado ❌");
                    socket.close();
                    return;
                }

                // Forward packets
                while (!socket.isClosed()) {
                    int pLen = in.readInt();
                    byte[] packet = new byte[pLen];
                    in.readFully(packet);
                    String msg = crypto.decrypt(packet);
                    logger.accept("[SERVER → TUNNEL] " + msg);

                    // Echo back (simulates routing)
                    byte[] response = crypto.encrypt("ACK:" + msg);
                    out.writeInt(response.length);
                    out.write(response);
                    out.flush();
                }
            } catch (Exception e) {
                logger.accept("[SERVER] Cliente desconectado: " + socket.getInetAddress().getHostAddress());
            }
        }
    }
}

// ─── CRYPTO ENGINE ────────────────────────────────────────────────────────────

class VPNCrypto {
    private static final String ALGO = "AES/CBC/PKCS5Padding";
    private static final int KEY_LEN = 256;
    private final SecretKey secretKey;

    public VPNCrypto(String password) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] salt = "VPN_STATIC_SALT!".getBytes();
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, KEY_LEN);
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    public byte[] encrypt(String plaintext) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGO);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(plaintext.getBytes("UTF-8"));
        // Prepend IV to ciphertext
        byte[] result = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
        return result;
    }

    public String decrypt(byte[] data) throws Exception {
        byte[] iv = new byte[16];
        byte[] encrypted = new byte[data.length - 16];
        System.arraycopy(data, 0, iv, 0, 16);
        System.arraycopy(data, 16, encrypted, 0, encrypted.length);
        Cipher cipher = Cipher.getInstance(ALGO);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
        return new String(cipher.doFinal(encrypted), "UTF-8");
    }
}
