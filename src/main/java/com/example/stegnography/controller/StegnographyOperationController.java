package com.example.stegnography.controller;

import com.example.stegnography.request.StegnographyOperationRequest;
import com.example.stegnography.response.StegnographyOperationResponse;
import com.example.stegnography.service.StegnographyOperationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


@RestController
@RequestMapping("api/stegnoOperation")
public class StegnographyOperationController {

    private final StegnographyOperationService stegnographyOperationService ;


    public StegnographyOperationController(StegnographyOperationService stegnographyOperationService) {
        this.stegnographyOperationService = stegnographyOperationService;
    }



    @PostMapping(
            value = "/insertMsg",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public String insertMsg(){


            return "";
    }

}
