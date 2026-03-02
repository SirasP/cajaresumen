<?php
include "conexion.php";

$usuario = $_POST['usuario'] ?? '';
$password = $_POST['password'] ?? '';
$rol = $_POST['rol'] ?? '';

if (empty($usuario) || empty($password) || empty($rol)) {
    http_response_code(400);
    echo "Campos incompletos.";
    exit;
}

// Hashear contraseña
$hash = password_hash($password, PASSWORD_DEFAULT);

$stmt = $conn->prepare("INSERT INTO usuarios (nombre_usuario, password, rol) VALUES (?, ?, ?)");
$stmt->bind_param("sss", $usuario, $hash, $rol);

if ($stmt->execute()) {
    echo "OK";
} else {
    http_response_code(500);
    echo "Error al insertar: " . $conn->error;
}
?>