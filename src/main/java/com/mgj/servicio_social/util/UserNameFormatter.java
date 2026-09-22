package com.mgj.servicio_social.util;

import com.mgj.servicio_social.model.Usuario;

public final class UserNameFormatter {

    private UserNameFormatter() {}

    public static String format(Usuario usuario) {
        String apellidos = usuario.getApellidos() != null ? usuario.getApellidos() : "";
        return (usuario.getNombres() + " " + apellidos).trim();
    }
}
