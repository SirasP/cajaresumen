<?php
include 'conexion.php'; // Asegúrate que define $conexion

// Obtener datos
$usuario = $_POST['usuario'] ?? '';
$efectivo = floatval($_POST['efectivo_contado'] ?? 0);
$saldo = floatval($_POST['saldo_sistema'] ?? 0);
$diferencia = floatval($_POST['diferencia'] ?? 0);
$fecha = date('Y-m-d H:i:s');

// Validación básica
if (empty($usuario)) {
    http_response_code(400);
    echo "Faltan datos.";
    exit;
}

// Insertar en base de datos
$query = "INSERT INTO cierres (usuario, efectivo_contado, saldo_sistema, diferencia, fecha)
          VALUES (?, ?, ?, ?, ?)";

$stmt = $conn->prepare($query);
$stmt->bind_param("sddds", $usuario, $efectivo, $saldo, $diferencia, $fecha);

if ($stmt->execute()) {
    http_response_code(200);
    echo "Cierre registrado";
} else {
    http_response_code(500);
    echo "Error al registrar";
}

$stmt->close();
$conn->close();
?>