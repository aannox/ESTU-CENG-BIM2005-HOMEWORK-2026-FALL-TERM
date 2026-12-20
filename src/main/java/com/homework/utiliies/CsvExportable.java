package com.homework.utiliies;

import java.util.List;

public interface CsvExportable {

    List<String> csvHeader();
    List<String> csvRow();
}
