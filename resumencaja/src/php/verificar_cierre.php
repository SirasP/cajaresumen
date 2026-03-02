<?php
include 'conexion.php';

$usuario = $_GET['usuario'] ?? '';
$hoy = date('Y-m-d');

$query = "SELECT id FROM cierres WHERE usuario = ? AND DATE(fecha) = ?";
$stmt = $conn->prepare($query);
$stmt->bind_param("ss", $usuario, $hoy);
$stmt->execute();
$result = $stmt->get_result();

echo $result->num_rows > 0 ? "1" : "0";

$stmt->close();
$conn->close();
?>