<?php
header("Content-Type: application/json");
include "conexion.php";

$usuario = $_GET['usuario'] ?? '';
$fecha = $_GET['fecha'] ?? ''; // ✅ solo una fecha

$query = "SELECT id, usuario, efectivo_contado, saldo_sistema, diferencia, fecha 
          FROM cierres 
          WHERE 1=1";

$parametros = [];
$tipos = "";

// Filtro por usuario si se especifica
if (!empty($usuario)) {
    $query .= " AND usuario = ?";
    $tipos .= "s";
    $parametros[] = $usuario;
}

// Filtro por fecha exacta
if (!empty($fecha)) {
    $query .= " AND DATE(fecha) = ?";
    $tipos .= "s";
    $parametros[] = $fecha;
}

$query .= " ORDER BY fecha DESC";

$stmt = $conn->prepare($query);

if (!empty($tipos)) {
    $stmt->bind_param($tipos, ...$parametros);
}

$stmt->execute();
$result = $stmt->get_result();

$cierres = [];
while ($fila = $result->fetch_assoc()) {
    $cierres[] = $fila;
}

echo json_encode($cierres);
