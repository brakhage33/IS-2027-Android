package es.uniovi.converter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    lateinit var editTextEuros: EditText
    lateinit var editTextDollars: EditText

    private lateinit var textViewExchangeRate: TextView

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        editTextEuros = findViewById(R.id.editTextEuros)
        editTextDollars = findViewById(R.id.editTextDollars)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        textViewExchangeRate = findViewById(R.id.textViewExchangeRate)

        viewModel.exchangeRate.observe(this) { data ->
            textViewExchangeRate.text =
                "Cambio: ${data.rate} USD por EUR\nFecha: ${data.date}"
        }

        viewModel.fetchExchangeRate()
    }

    private fun convert(source: EditText, destination: EditText, factor: Double) {
        val text = source.text.toString()
        val value = text.toDoubleOrNull()
        if (value == null) {
            destination.setText("")
            return
        }
        destination.setText((value * factor).toString())
    }

    fun onClickToEuros(view: View) {
        val rate = viewModel.exchangeRate.value?.rate ?: 1.16
        convert(editTextDollars, editTextEuros, 1 / rate)
    }

    fun onClickToDollars(view: View) {
        val rate = viewModel.exchangeRate.value?.rate ?: 1.16
        convert(editTextEuros, editTextDollars, rate)
    }
}