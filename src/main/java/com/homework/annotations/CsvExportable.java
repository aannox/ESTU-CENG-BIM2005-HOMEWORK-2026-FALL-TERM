package com.homework.annotations;

import java.util.List;

public interface CsvExportable {

    List<String> csvHeader();
    List<String> csvRow();
}
