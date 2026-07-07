package com.example.calculator

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.calculator.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var firstOperand: Double? = null
    private var currentOperation: Operation = Operation.NONE
    private var isNewOperation = true
    private val calculatorLogic = CalculatorLogic()
    private val history = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupButtons()
        setupExpansionLogic()
    }

    private fun setupButtons() {
        val numberButtons = listOf(
            binding.btn0, binding.btn1, binding.btn2, binding.btn3, binding.btn4,
            binding.btn5, binding.btn6, binding.btn7, binding.btn8, binding.btn9
        )

        numberButtons.forEach { button ->
            button.setOnClickListener { 
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                returnToNormal()
                appendNumber(button.text.toString()) 
            }
        }

        binding.btnDot.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            returnToNormal()
            appendDot()
        }

        binding.btnPlus.setOnClickListener { returnToNormal(); setOperation(Operation.ADD) }
        binding.btnMinus.setOnClickListener { returnToNormal(); setOperation(Operation.SUBTRACT) }
        binding.btnMultiply.setOnClickListener { returnToNormal(); setOperation(Operation.MULTIPLY) }
        binding.btnDivide.setOnClickListener { returnToNormal(); setOperation(Operation.DIVIDE) }

        binding.btnPercent.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            returnToNormal()
            applyPercent()
        }

        binding.btnEqual.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            returnToNormal()
            performCalculation() 
        }
        
        binding.btnC.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            returnToNormal()
            clear() 
        }
        
        binding.btnDel.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            returnToNormal()
            deleteLast()
        }
    }

    private fun setupExpansionLogic() {
        val toggleExpansion = {
            if (binding.buttonContainer.visibility == View.VISIBLE) {
                // Expand History
                binding.buttonContainer.visibility = View.GONE
                binding.btnExpand.visibility = View.VISIBLE
                binding.btnClearHistory.visibility = View.VISIBLE
                binding.tvDisplay.visibility = View.GONE
                binding.tvFormula.visibility = View.GONE
            } else {
                // Collapse History
                returnToNormal()
            }
        }

        binding.historyScroll.setOnClickListener { toggleExpansion() }
        binding.tvHistory.setOnClickListener { toggleExpansion() }
        binding.btnExpand.setOnClickListener { toggleExpansion() }
        binding.btnClearHistory.setOnClickListener {
            history.clear()
            updateHistoryView()
        }
    }

    private fun returnToNormal() {
        if (binding.buttonContainer.visibility != View.VISIBLE) {
            binding.buttonContainer.visibility = View.VISIBLE
            binding.btnExpand.visibility = View.GONE
            binding.btnClearHistory.visibility = View.GONE
            binding.tvDisplay.visibility = View.VISIBLE
            binding.tvFormula.visibility = View.VISIBLE
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        firstOperand?.let { outState.putDouble("firstOperand", it) }
        outState.putString("currentOperation", currentOperation.name)
        outState.putBoolean("isNewOperation", isNewOperation)
        outState.putString("displayText", binding.tvDisplay.text.toString())
        outState.putString("formulaText", binding.tvFormula.text.toString())
        outState.putStringArrayList("history", ArrayList(history))
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        if (savedInstanceState.containsKey("firstOperand")) {
            firstOperand = savedInstanceState.getDouble("firstOperand")
        }
        currentOperation = Operation.valueOf(savedInstanceState.getString("currentOperation") ?: Operation.NONE.name)
        isNewOperation = savedInstanceState.getBoolean("isNewOperation")
        binding.tvDisplay.text = savedInstanceState.getString("displayText") ?: getString(R.string.digit_0)
        binding.tvFormula.text = savedInstanceState.getString("formulaText") ?: ""
        savedInstanceState.getStringArrayList("history")?.let {
            history.clear()
            history.addAll(it)
            updateHistoryView()
        }
    }

    private fun appendNumber(number: String) {
        if (isNewOperation) {
            binding.tvDisplay.text = number
            isNewOperation = false
        } else {
            val currentText = binding.tvDisplay.text.toString()
            if (currentText == getString(R.string.digit_0)) {
                binding.tvDisplay.text = number
            } else if (currentText.length < 12) {
                binding.tvDisplay.append(number)
            }
        }
    }

    private fun appendDot() {
        if (isNewOperation) {
            binding.tvDisplay.text = "0."
            isNewOperation = false
            return
        }
        val currentText = binding.tvDisplay.text.toString()
        if (!currentText.contains(".")) {
            binding.tvDisplay.append(".")
        }
    }

    private fun deleteLast() {
        val currentText = binding.tvDisplay.text.toString()
        if (currentText.length > 1) {
            binding.tvDisplay.text = currentText.substring(0, currentText.length - 1)
        } else {
            binding.tvDisplay.text = getString(R.string.digit_0)
            isNewOperation = true
        }
    }

    private fun setOperation(operation: Operation) {
        val currentText = binding.tvDisplay.text.toString()
        val value = currentText.toDoubleOrNull() ?: 0.0
        
        if (firstOperand != null && !isNewOperation && currentOperation != Operation.NONE) {
            performCalculation()
            firstOperand = binding.tvDisplay.text.toString().toDoubleOrNull()
        } else {
            firstOperand = value
        }
        
        currentOperation = operation
        isNewOperation = true
        updateFormula()
    }

    private fun applyPercent() {
        val currentText = binding.tvDisplay.text.toString()
        val value = currentText.toDoubleOrNull() ?: 0.0
        val result = value / 100.0
        binding.tvDisplay.text = formatResult(result)
        isNewOperation = true
    }

    private fun performCalculation() {
        val op = currentOperation
        val first = firstOperand
        if (op == Operation.NONE || first == null) return

        val secondOperand = binding.tvDisplay.text.toString().toDoubleOrNull() ?: 0.0
        try {
            val result = calculatorLogic.calculate(first, secondOperand, op)
            val formula = String.format(Locale.US, "%s %s %s =", 
                formatResult(first), op.symbol, formatResult(secondOperand))
                
            val resultStr = formatResult(result)
            binding.tvFormula.text = formula
            binding.tvDisplay.text = resultStr
            
            // Add to history at the top
            history.add(0, "$formula $resultStr")
            updateHistoryView()
            
            firstOperand = null
            currentOperation = Operation.NONE
            isNewOperation = true
        } catch (e: ArithmeticException) {
            Toast.makeText(this, e.message, Toast.LENGTH_SHORT).show()
            clear()
        }
    }

    private fun updateHistoryView() {
        binding.tvHistory.text = history.joinToString("\n")
        binding.historyScroll.post {
            binding.historyScroll.fullScroll(View.FOCUS_UP)
        }
    }

    private fun updateFormula() {
        val first = firstOperand
        if (first != null && currentOperation != Operation.NONE) {
            binding.tvFormula.text = String.format(Locale.US, "%s %s", 
                formatResult(first), currentOperation.symbol)
        } else {
            binding.tvFormula.text = ""
        }
    }

    private fun formatResult(result: Double): String {
        return if ((result % 1.0) == 0.0) {
            result.toLong().toString()
        } else {
            val formatted = String.format(Locale.US, "%.8f", result).trimEnd('0').trimEnd('.')
            if (formatted.length > 12) {
                String.format(Locale.US, "%.4e", result)
            } else {
                formatted
            }
        }
    }

    private fun clear() {
        binding.tvDisplay.text = getString(R.string.digit_0)
        binding.tvFormula.text = ""
        firstOperand = null
        currentOperation = Operation.NONE
        isNewOperation = true
    }
}
