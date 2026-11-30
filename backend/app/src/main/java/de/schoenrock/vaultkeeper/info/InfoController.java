package de.schoenrock.vaultkeeper.info;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InfoController {

    private final AppInfoProperties properties;

    public InfoController(AppInfoProperties properties){
        this.properties = properties;
    }

    @GetMapping("/info")
    public InfoResponse info(){
        return new InfoResponse(properties.name(), properties.version());
    }


}
