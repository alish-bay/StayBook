package org.akusher.staybook.user.controller;

import lombok.RequiredArgsConstructor;
import org.akusher.staybook.auth.AuthService.Account;
import org.akusher.staybook.user.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService favorites;

    @GetMapping
    public List<Long> list(@AuthenticationPrincipal Account account) {
        return favorites.list(account.id());
    }

    @PutMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@AuthenticationPrincipal Account account, @PathVariable Long roomId) {
        favorites.save(account.id(), roomId);
    }

    @DeleteMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Account account, @PathVariable Long roomId) {
        favorites.remove(account.id(), roomId);
    }
}
