package com.example.sqlite;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

    public class FirebaseActivity extends AppCompatActivity {

        private EditText edtNombre, edtDescripcion, edtCantidad;
        private TextView txtRegistros;

        private DatabaseReference referencia;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_firebase);

            // Conectar con nuestra base de datos Firebase
            FirebaseDatabase database = FirebaseDatabase.getInstance(
                    "https://inebtariosqlite-default-rtdb.firebaseio.com/"
            );

            referencia = database.getReference("productos");

            // Conectar los elementos del XML con Java
            edtNombre = findViewById(R.id.edtNombreFirebase);
            edtDescripcion = findViewById(R.id.edtDescripcionFirebase);
            edtCantidad = findViewById(R.id.edtCantidadFirebase);
            txtRegistros = findViewById(R.id.txtRegistrosFirebase);

            Button btnGuardar = findViewById(R.id.btnGuardarFirebase);
            Button btnConsultar = findViewById(R.id.btnConsultarFirebase);

            // Botón para guardar
            btnGuardar.setOnClickListener(v -> guardarProducto());

            // Botón para consultar
            btnConsultar.setOnClickListener(v -> consultarProductos());
        }

        private void guardarProducto() {

            String nombre = edtNombre.getText().toString().trim();
            String descripcion = edtDescripcion.getText().toString().trim();
            String cantidadTexto = edtCantidad.getText().toString().trim();

            if (nombre.isEmpty() || descripcion.isEmpty()
                    || cantidadTexto.isEmpty()) {
                Toast.makeText(this,
                        "Completa todos los campos",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            int cantidad;

            try {
                cantidad = Integer.parseInt(cantidadTexto);

                if (cantidad <= 0) {
                    Toast.makeText(this,
                            "La cantidad debe ser mayor que cero",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

            } catch (NumberFormatException e) {
                Toast.makeText(this,
                        "Ingresa una cantidad válida",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Crear el registro del producto
            Map<String, Object> producto = new HashMap<>();
            producto.put("nombre", nombre);
            producto.put("descripcion", descripcion);
            producto.put("cantidad", cantidad);

            // Generar un identificador único y guardar
            referencia.push().setValue(producto)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this,
                                "Producto guardado en Firebase",
                                Toast.LENGTH_SHORT).show();

                        edtNombre.setText("");
                        edtDescripcion.setText("");
                        edtCantidad.setText("");

                        consultarProductos();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this,
                                "Error al guardar: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
        }

        private void consultarProductos() {

            referencia.addListenerForSingleValueEvent(
                    new ValueEventListener() {

                        @Override
                        public void onDataChange(DataSnapshot snapshot) {

                            StringBuilder resultado = new StringBuilder();

                            if (!snapshot.exists()) {
                                txtRegistros.setText(
                                        "Todavía no hay productos guardados."
                                );
                                return;
                            }

                            for (DataSnapshot producto : snapshot.getChildren()) {

                                String nombre = producto.child("nombre")
                                        .getValue(String.class);

                                String descripcion = producto.child("descripcion")
                                        .getValue(String.class);

                                Long cantidad = producto.child("cantidad")
                                        .getValue(Long.class);

                                resultado.append("Producto: ")
                                        .append(nombre)
                                        .append("\nDescripción: ")
                                        .append(descripcion)
                                        .append("\nCantidad: ")
                                        .append(cantidad)
                                        .append("\n\n");
                            }

                            txtRegistros.setText(resultado.toString());
                        }

                        @Override
                        public void onCancelled(DatabaseError error) {
                            Toast.makeText(FirebaseActivity.this,
                                    "Error al consultar: " + error.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
            );
        }
    }


