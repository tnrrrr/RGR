package com.example.lab3_clean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
public class SqlController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/")
    public String home(Model model, Authentication authentication) {
        addUserInfo(model, authentication);
        return "main";
    }

    @PostMapping("/execute")
    public String executeCommand(@RequestParam("command") String command, Model model, Authentication authentication) {
        addUserInfo(model, authentication);

        String cmd = command.trim();
        // Прибираємо зайві пробіли для полегшення перевірки
        String lowerCmd = cmd.toLowerCase().replaceAll("\\s+", " ");

        // Перевірка прав адміністратора (тільки адмін може змінювати дані)
        boolean isAdmin = authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));

        try {
            // 1. SELECT - Доступно всім (User та Admin)
            if (lowerCmd.startsWith("select")) {
                List<Map<String, Object>> result = jdbcTemplate.queryForList(cmd);
                model.addAttribute("result", result);
                model.addAttribute("successMessage", "Знайдено записів: " + result.size());
            }
            // 2. INSERT - Тільки ADMIN
            // Формат: insert olympics (olimpiada='...', vid_sportu='...', sportsmen='...')
            else if (lowerCmd.startsWith("insert olympics")) {
                if (!isAdmin) {
                    model.addAttribute("error", "ACCESS DENIED: Тільки ADMIN може додавати дані!");
                } else {
                    handleInsert(cmd, model);
                }
            }
            // 3. DELETE - Тільки ADMIN
            // Формат: delete olympics (id='...')
            else if (lowerCmd.startsWith("delete olympics")) {
                if (!isAdmin) {
                    model.addAttribute("error", "ACCESS DENIED: Тільки ADMIN може видаляти дані!");
                } else {
                    handleDelete(cmd, model);
                }
            }
            else {
                model.addAttribute("error", "Невідома команда! Перевірте синтаксис.");
            }
        } catch (Exception e) {
            model.addAttribute("error", "SQL Помилка: " + e.getMessage());
        }

        model.addAttribute("lastCommand", command);
        return "main";
    }

    // Додаємо інформацію про користувача на сторінку
    private void addUserInfo(Model model, Authentication auth) {
        if (auth != null) {
            model.addAttribute("username", auth.getName());
            boolean isAdmin = auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
            model.addAttribute("role", isAdmin ? "ADMIN" : "USER");
            model.addAttribute("isAdmin", isAdmin);
        }
    }

    // Логіка вставки для Олімпіади
    private void handleInsert(String command, Model model) {
        String olimpiada = extractValue(command, "olimpiada");
        String vidSportu = extractValue(command, "vid_sportu");
        String sportsmen = extractValue(command, "sportsmen");

        if (olimpiada != null && vidSportu != null && sportsmen != null) {
            jdbcTemplate.update("INSERT INTO olympics (olimpiada, vid_sportu, sportsmen) VALUES (?, ?, ?)",
                    olimpiada, vidSportu, sportsmen);
            model.addAttribute("successMessage", "Успішно додано: " + sportsmen + " (" + vidSportu + ")");
        } else {
            model.addAttribute("error", "Помилка формату! Приклад: insert olympics (olimpiada='Paris', vid_sportu='Judo', sportsmen='Name')");
        }
    }

    // Логіка видалення
    private void handleDelete(String command, Model model) {
        String idStr = extractValue(command, "id");
        if (idStr != null) {
            try {
                int rows = jdbcTemplate.update("DELETE FROM olympics WHERE id = ?", Integer.parseInt(idStr));
                model.addAttribute("successMessage", "Видалено записів: " + rows);
            } catch (NumberFormatException e) {
                model.addAttribute("error", "ID має бути числом!");
            }
        } else {
            model.addAttribute("error", "ID не знайдено. Приклад: delete olympics (id='1')");
        }
    }

    // Допоміжний метод для витягування даних з лапок '...'
    private String extractValue(String text, String key) {
        Pattern pattern = Pattern.compile(key + "\\s*=\\s*'([^']*)'", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
}