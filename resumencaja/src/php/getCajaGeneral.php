<?php
header('Content-Type: application/json');
include 'conexion.php'; // conexión MySQLi con $conn

$usuario = $_GET['usuario'] ?? '';
$rol = $_GET['rol'] ?? '';

$datos = [];

if ($rol === 'admin') {
    // Admin ve todo
    $query = "SELECT fecha AS hora, tipo, monto, descripcion, usuario FROM movimientos ORDER BY fecha DESC";
    $stmt = $conn->prepare($query);
} else {
    // Usuario común: solo ve sus propios movimientos
    $query = "SELECT fecha AS hora, tipo, monto, descripcion, usuario FROM movimientos WHERE usuario = ? ORDER BY fecha DESC";
    $stmt = $conn->prepare($query);
    $stmt->bind_param("s", $usuario);
}

$stmt->execute();
$result = $stmt->get_result();

while ($row = $result->fetch_assoc()) {
    $datos[] = [
        "hora" => $row["hora"],
        "tipo" => ucfirst($row["tipo"]),
        "monto" => (float) $row["monto"],
        "descripcion" => $row["descripcion"],
        "usuario" => $row["usuario"] ?? "Sin usuario"
    ];
}

echo json_encode($datos, JSON_UNESCAPED_UNICODE);
$stmt->close();
$conn->close();
