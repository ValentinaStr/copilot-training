package com.example.currency.ui;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

@Controller
@ConditionalOnProperty(prefix = "ui", name = "enabled", havingValue = "true")
public class UiController {

    @GetMapping({"/ui", "/ui/"})
    public RedirectView redirectToIndex() {
        return new RedirectView("/ui/index.html");
    }
}
