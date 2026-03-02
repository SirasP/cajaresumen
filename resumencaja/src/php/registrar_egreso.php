<?php
include 'conexion.php';

$tipo = $_POST['tipo'] ?? '';
$descripcion = $_POST['descripcion'] ?? '';
$monto = floatval($_POST['monto'] ?? 0);
$usuario = $_POST['usuario'] ?? 'sistema';

$fecha = date('Y-m-d H:i:s');

$query = "INSERT INTO movimientos (tipo, descripcion, monto, fecha, usuario)
          VALUES (?, ?, ?, ?, ?)";
$stmt = $conn->prepare($query);
$stmt->bind_param("ssdss", $tipo, $descripcion, $monto, $fecha, $usuario);
$stmt->execute();

echo "OK";
?>
