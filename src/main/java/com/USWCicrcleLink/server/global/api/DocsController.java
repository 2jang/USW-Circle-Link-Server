package com.USWCicrcleLink.server.global.api;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DocsController {

    // API 문서 화면(Scalar, templates/scalar.html). 내용은 springdoc 이 만드는 /v3/api-docs 다.
    @GetMapping("/docs")
    public String docs() {
        return "scalar";
    }

    // 예전에는 루트(/)가 Swagger UI 였다. 문서는 이제 /docs 하나라 그리로 보낸다.
    @GetMapping("/")
    public String root() {
        return "redirect:/docs";
    }
}
