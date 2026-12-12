package com.example.obsi.io;

import com.example.obsi.calculation.BooksInput;
import com.example.obsi.calculation.DeviationRule;

public record ParsedInput(String calculationTime, BooksInput books, DeviationRule deviationRule) {
}
