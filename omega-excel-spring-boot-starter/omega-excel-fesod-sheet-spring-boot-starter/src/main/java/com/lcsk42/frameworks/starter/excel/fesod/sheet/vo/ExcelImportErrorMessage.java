package com.lcsk42.frameworks.starter.excel.fesod.sheet.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ExcelImportErrorMessage {

    private Long lineNumber;

    private Set<String> errors = new HashSet<>();
}
