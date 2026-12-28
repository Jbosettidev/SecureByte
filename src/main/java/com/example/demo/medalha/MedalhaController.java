package com.example.demo.medalha;

import lombok.RequiredArgsConstructor;
import com.example.demo.usuario.UsuarioServices;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MedalhaController {

    private final MedalhaServices medalhaServices;
    private final UsuarioServices usuarioServices;

    @GetMapping("/medalhas")
    public ResponseEntity<List<Medalha>> listar() {
        return ResponseEntity.ok(medalhaServices.listarTodas());
    }

    @GetMapping("/medalhas/{id}")
    public ResponseEntity<Medalha> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(medalhaServices.buscarPorId(id));
    }

    @PostMapping("/medalhas")
    public ResponseEntity<Medalha> criar(@RequestBody Medalha medalha) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medalhaServices.criar(medalha));
    }

    @PutMapping("/medalhas/{id}")
    public ResponseEntity<Medalha> atualizar(@PathVariable Long id, @RequestBody Medalha medalha) {
        return ResponseEntity.ok(medalhaServices.atualizar(id, medalha));
    }

    @DeleteMapping("/medalhas/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        medalhaServices.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{usuarioId}/medalhas")
    public ResponseEntity<List<UsuarioMedalha>> listarMedalhasDoUsuario(@PathVariable Long usuarioId, Authentication authentication) {
        usuarioServices.buscarDoUsuario(usuarioId, authentication.getName());
        return ResponseEntity.ok(medalhaServices.listarMedalhasDoUsuario(usuarioId));
    }

    @GetMapping("/usuarios/{usuarioId}/medalhas/{medalhaId}")
    public ResponseEntity<UsuarioMedalha> buscarMedalhaDoUsuario(@PathVariable Long usuarioId,
                                                                 @PathVariable Long medalhaId, Authentication authentication) {
        usuarioServices.buscarDoUsuario(usuarioId, authentication.getName());
        return ResponseEntity.ok(medalhaServices.buscarMedalhaDoUsuario(usuarioId, medalhaId));
    }

}
