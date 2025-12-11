package com.givegita.quizreport.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressData {
    private String name;
    private String address;
    private String phone;

    public String getCombinedText() {
        return name + "\n" + address + "\n" + phone;
    }
}
