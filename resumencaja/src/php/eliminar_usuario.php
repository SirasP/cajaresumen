<?php
include 'conexion.php';

$id = $_GET['id'] ?? null;

if ($id === null) {
    http_response_code(400);
    echo "ID no proporcionado";
    exit;
}

$stmt = $conn->prepare("DELETE FROM usuarios WHERE id = ?");
$stmt->bind_param("i", $id);

if ($stmt->execute()) {
    echo "Usuario eliminado correctamente";
} else {
    http_response_code(500);
    echo "Error al eliminar usuario";
}
?>