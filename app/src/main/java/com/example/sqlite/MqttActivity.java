package com.example.sqlite;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MqttActivity extends AppCompatActivity {

    private static final String SERVIDOR =
            "tcp://broker.hivemq.com:1883";

    // Tema público de prueba. No enviar información privada.
    private static final String TEMA =
            "inventario/sqlite/demo_48291";

    private MqttClient cliente;

    private EditText edtMensaje;
    private TextView txtEstado, txtMensajes;
    private Button btnConectar, btnEnviar, btnDesconectar;

    private final ExecutorService ejecutor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mqtt);

        edtMensaje = findViewById(R.id.edtMensajeMqtt);
        txtEstado = findViewById(R.id.txtEstadoMqtt);
        txtMensajes = findViewById(R.id.txtMensajesMqtt);

        btnConectar = findViewById(R.id.btnConectarMqtt);
        btnEnviar = findViewById(R.id.btnEnviarMqtt);
        btnDesconectar = findViewById(R.id.btnDesconectarMqtt);

        btnConectar.setOnClickListener(v -> conectar());
        btnEnviar.setOnClickListener(v -> enviarMensaje());
        btnDesconectar.setOnClickListener(v -> desconectar());
    }

    private void conectar() {

        btnConectar.setEnabled(false);
        txtEstado.setText("Conectando al servidor...");

        ejecutor.execute(() -> {
            try {

                String idCliente = "SQLiteAndroid_" +
                        UUID.randomUUID().toString().replace("-", "")
                                .substring(0, 12);

                cliente = new MqttClient(
                        SERVIDOR,
                        idCliente,
                        new MemoryPersistence()
                );

                cliente.setCallback(new MqttCallback() {

                    @Override
                    public void connectionLost(Throwable causa) {
                        runOnUiThread(() -> {
                            txtEstado.setText(
                                    "Estado: Conexión perdida"
                            );
                            btnEnviar.setEnabled(false);
                            btnConectar.setEnabled(true);
                            mostrarMensaje("Se perdió la conexión.");
                        });
                    }

                    @Override
                    public void messageArrived(
                            String tema, MqttMessage mensaje) {

                        String contenido = new String(
                                mensaje.getPayload(),
                                StandardCharsets.UTF_8
                        );

                        runOnUiThread(() -> mostrarMensaje(
                                "RECIBIDO [" + tema + "]: " + contenido
                        ));
                    }

                    @Override
                    public void deliveryComplete(
                            org.eclipse.paho.client.mqttv3.IMqttDeliveryToken token) {
                        // El envío fue entregado al cliente MQTT.
                    }
                });

                MqttConnectOptions opciones =
                        new MqttConnectOptions();

                opciones.setCleanSession(true);
                opciones.setConnectionTimeout(15);
                opciones.setKeepAliveInterval(30);

                cliente.connect(opciones);

                cliente.subscribe(TEMA, 0);

                runOnUiThread(() -> {
                    txtEstado.setText("Estado: Conectado");
                    btnEnviar.setEnabled(true);
                    btnConectar.setEnabled(false);
                    mostrarMensaje("Conectado al bróker MQTT.");
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    txtEstado.setText("Estado: Error de conexión");
                    btnConectar.setEnabled(true);
                    mostrarMensaje("Error: " + e.getMessage());
                });
            }
        });
    }

    private void enviarMensaje() {

        String texto = edtMensaje.getText().toString().trim();

        if (texto.isEmpty()) {
            Toast.makeText(this,
                    "Escribe un mensaje",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (cliente == null || !cliente.isConnected()) {
            Toast.makeText(this,
                    "Primero debes conectarte",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnEnviar.setEnabled(false);

        ejecutor.execute(() -> {
            try {

                MqttMessage mensaje = new MqttMessage(
                        texto.getBytes(StandardCharsets.UTF_8)
                );

                mensaje.setQos(0);

                cliente.publish(TEMA, mensaje);

                runOnUiThread(() -> {
                    mostrarMensaje("ENVIADO: " + texto);
                    edtMensaje.setText("");
                    btnEnviar.setEnabled(
                            cliente != null && cliente.isConnected()
                    );
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    mostrarMensaje("Error al enviar: " +
                            e.getMessage());
                    btnEnviar.setEnabled(
                            cliente != null && cliente.isConnected()
                    );
                });
            }
        });
    }

    private void desconectar() {

        ejecutor.execute(() -> {
            try {

                if (cliente != null && cliente.isConnected()) {
                    cliente.disconnect();
                    cliente.close();
                }

                runOnUiThread(() -> {
                    txtEstado.setText("Estado: Desconectado");
                    btnEnviar.setEnabled(false);
                    btnConectar.setEnabled(true);
                    mostrarMensaje("Desconectado del servidor.");
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        mostrarMensaje("Error: " + e.getMessage())
                );
            }
        });
    }

    private void mostrarMensaje(String mensaje) {

        String anterior = txtMensajes.getText().toString();

        if (anterior.equals("Aquí aparecerán los mensajes.")) {
            anterior = "";
        }

        txtMensajes.setText(
                anterior + "\n" + mensaje
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        ejecutor.execute(() -> {
            try {
                if (cliente != null && cliente.isConnected()) {
                    cliente.disconnect();
                    cliente.close();
                }
            } catch (Exception ignored) {
            }
        });

        ejecutor.shutdown();
    }
}
