<?php
$host = 'localhost';       // o 127.0.0.1
$usuario = 'root';
$contrasena = 'admin1';
$base_datos = 'ResumenCaja';

$conn = new mysqli($host, $usuario, $contrasena, $base_datos);

if ($conn->connect_error) {
    die("❌ Error de conexión: " . $conn->connect_error);
}

$conn->set_charset("utf8mb4");
?>
