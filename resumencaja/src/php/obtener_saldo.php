<?php
include 'conexion.php';

$hoy = date('Y-m-d');
$usuario = $_GET['usuario'] ?? '';
$rol = $_GET['rol'] ?? '';

if (empty($usuario)) {
    die("Usuario no especificado.");
}

if ($rol === 'admin') {
    // Admin: muestra saldo total del sistema (sin filtrar por usuario)
    $query = "SELECT 
                 SUM(CASE WHEN tipo = 'ingreso' THEN monto ELSE 0 END) - 
                 SUM(CASE WHEN tipo = 'egreso' THEN monto ELSE 0 END) AS saldo
              FROM movimientos
              WHERE DATE(fecha) = ?";
    $stmt = $conn->prepare($query);
    $stmt->bind_param("s", $hoy);
} else {
    // Usuario: saldo personal
    $query = "SELECT 
                 SUM(CASE WHEN tipo = 'ingreso' THEN monto ELSE 0 END) - 
                 SUM(CASE WHEN tipo = 'egreso' THEN monto ELSE 0 END) AS saldo
              FROM movimientos
              WHERE DATE(fecha) = ? AND usuario = ?";
    $stmt = $conn->prepare($query);
    $stmt->bind_param("ss", $hoy, $usuario);
}

if (!$stmt) {
    die("Error al preparar: " . $conn->error);
}

if (!$stmt->execute()) {
    die("Error al ejecutar: " . $stmt->error);
}

$result = $stmt->get_result();
$fila = $result->fetch_assoc();
$saldo = $fila['saldo'] ?? 0;

echo $saldo;
?>