<?php
include 'conexion.php';

$usuario = $_GET['usuario'] ?? '';
$clave = $_GET['clave'] ?? '';

$sql = "SELECT * FROM usuarios WHERE nombre_usuario = ?";
$stmt = $conn->prepare($sql);
$stmt->bind_param("s", $usuario);
$stmt->execute();
$result = $stmt->get_result();

if ($row = $result->fetch_assoc()) {
    // Verificar hash
    if (password_verify($clave, $row['password'])) {
        echo json_encode([
            "success" => true,
            "usuario" => $row["nombre_usuario"],
            "rol" => $row["rol"]
        ]);
    } else {
        echo json_encode(["success" => false, "message" => "Contraseña incorrecta"]);
    }
} else {
    echo json_encode(["success" => false, "message" => "Usuario no encontrado"]);
}
?>