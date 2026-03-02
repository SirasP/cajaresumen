<?php
include 'conexion.php';

header("Content-Type: application/json");

$sql = "SELECT id, nombre_usuario AS nombre, rol FROM usuarios ORDER BY id DESC";
$result = $conn->query($sql);

$usuarios = [];

while ($row = $result->fetch_assoc()) {
    $usuarios[] = $row;
}

echo json_encode($usuarios);
?>
