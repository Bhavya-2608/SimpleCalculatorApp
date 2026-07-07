package com.example.calculator

enum class Operation(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷"),
    NONE("")
}

class CalculatorLogic {
    fun calculate(firstOperand: Double, secondOperand: Double, operation: Operation): Double {
        return when (operation) {
            Operation.ADD -> firstOperand + secondOperand
            Operation.SUBTRACT -> firstOperand - secondOperand
            Operation.MULTIPLY -> firstOperand * secondOperand
            Operation.DIVIDE -> {
                if (secondOperand == 0.0) throw ArithmeticException("Cannot divide by zero")
                firstOperand / secondOperand
            }
            Operation.NONE -> secondOperand
        }
    }
}
