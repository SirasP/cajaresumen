<?php
include "conexion.php";

$usuario = $_GET['usuario'] ?? '';
$rol = $_GET['rol'] ?? '';

$usuarios = [];

if (strtolower(trim($rol)) === 'admin') {
    // Admin: muestra todos los usuarios válidos
    $result = $conn->query("SELECT DISTINCT usuario FROM movimientos WHERE usuario IS NOT NULL AND usuario != '' ORDER BY usuario");
    while ($row = $result->fetch_assoc()) {
        $usuarios[] = $row['usuario'];
    }
} else {
    // Usuario normal: solo su propio nombre
    if (!empty($usuario)) {
        $usuarios[] = $usuario;
    }
}

echo json_encode($usuarios);
