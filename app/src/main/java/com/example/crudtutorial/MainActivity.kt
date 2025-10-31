package com.example.crudtutorial

import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var bancoDados: SQLiteDatabase

    // Login
    private lateinit var loginSection: LinearLayout
    private lateinit var editTextUsername: EditText
    private lateinit var editTextPassword: EditText
    private lateinit var buttonLogin: Button

    // CRUD
    private lateinit var crudSection: LinearLayout
    private lateinit var editTextNome: EditText
    private lateinit var editTextIdade: EditText
    private lateinit var buttonInserir: Button
    private lateinit var buttonSair: Button
    private lateinit var listViewDados: ListView

    private var pessoaSelecionadaId: Int? = null
    private val listaIds = ArrayList<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Inicializa elementos
        loginSection = findViewById(R.id.loginSection)
        editTextUsername = findViewById(R.id.editTextUsername)
        editTextPassword = findViewById(R.id.editTextPassword)
        buttonLogin = findViewById(R.id.buttonLogin)

        crudSection = findViewById(R.id.crudSection)
        editTextNome = findViewById(R.id.editTextNome)
        editTextIdade = findViewById(R.id.editTextIdade)
        buttonInserir = findViewById(R.id.buttonInserir)
        buttonSair = findViewById(R.id.buttonSair)
        listViewDados = findViewById(R.id.listViewDados)

        // Ajusta margens para sistema de barras
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        criarBancoDados()
        listarDados()

        // Login
        buttonLogin.setOnClickListener {
            val username = editTextUsername.text.toString().trim()
            val password = editTextPassword.text.toString().trim()

            if (username == "admin" && password == "1234") {
                Toast.makeText(this, "Login bem-sucedido!", Toast.LENGTH_SHORT).show()
                loginSection.visibility = LinearLayout.GONE
                crudSection.visibility = LinearLayout.VISIBLE
            } else {
                Toast.makeText(this, "Usuário ou senha incorretos", Toast.LENGTH_SHORT).show()
            }
        }

        // Inserir / atualizar
        buttonInserir.setOnClickListener {
            val nome = editTextNome.text.toString().trim()
            val idadeStr = editTextIdade.text.toString().trim()

            if (nome.isEmpty() || idadeStr.isEmpty()) {
                Toast.makeText(this, "Preencha nome e idade", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val idade = idadeStr.toIntOrNull()
            if (idade == null) {
                Toast.makeText(this, "Idade inválida", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pessoaSelecionadaId == null) {
                inserirDados(nome, idade)
                Toast.makeText(this, "Dados inseridos!", Toast.LENGTH_SHORT).show()
            } else {
                atualizarDados(pessoaSelecionadaId!!, nome, idade)
                Toast.makeText(this, "Dados atualizados!", Toast.LENGTH_SHORT).show()
                pessoaSelecionadaId = null
                buttonInserir.text = "Adicionar"
            }

            editTextNome.text.clear()
            editTextIdade.text.clear()
            listarDados() // Atualiza a lista imediatamente
        }

        // Selecionar para atualizar
        listViewDados.setOnItemClickListener { _, _, position, _ ->
            pessoaSelecionadaId = listaIds[position]
            val cursor = bancoDados.rawQuery(
                "SELECT nome, idade FROM pessoas WHERE id = ?",
                arrayOf(pessoaSelecionadaId.toString())
            )
            cursor.use { // garante fechamento automático
                if (it.moveToFirst()) {
                    editTextNome.setText(it.getString(it.getColumnIndexOrThrow("nome")))
                    editTextIdade.setText(it.getInt(it.getColumnIndexOrThrow("idade")).toString())
                    buttonInserir.text = "Atualizar"
                }
            }
        }

        // Deletar
        listViewDados.setOnItemLongClickListener { _, _, position, _ ->
            val idParaDeletar = listaIds[position]
            deletarDados(idParaDeletar)
            Toast.makeText(this, "Registro deletado", Toast.LENGTH_SHORT).show()
            // Se o item deletado estava selecionado para edição, resetar
            if (pessoaSelecionadaId == idParaDeletar) {
                pessoaSelecionadaId = null
                buttonInserir.text = "Adicionar"
                editTextNome.text.clear()
                editTextIdade.text.clear()
            }
            listarDados()
            true
        }

        // Sair
        buttonSair.setOnClickListener {
            crudSection.visibility = LinearLayout.GONE
            loginSection.visibility = LinearLayout.VISIBLE
            editTextUsername.text.clear()
            editTextPassword.text.clear()
        }
    }

    private fun criarBancoDados() {
        try {
            bancoDados = openOrCreateDatabase("crud.db", MODE_PRIVATE, null)
            bancoDados.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pessoas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nome TEXT NOT NULL,
                    idade INTEGER NOT NULL
                )
                """.trimIndent()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao criar banco de dados", Toast.LENGTH_SHORT).show()
        }
    }

    private fun listarDados() {
        try {
            val cursor = bancoDados.rawQuery("SELECT * FROM pessoas ORDER BY id DESC", null)
            val dados = ArrayList<String>()
            listaIds.clear()

            cursor.use { // garante fechamento
                if (it.moveToFirst()) {
                    do {
                        val id = it.getInt(it.getColumnIndexOrThrow("id"))
                        val nome = it.getString(it.getColumnIndexOrThrow("nome"))
                        val idade = it.getInt(it.getColumnIndexOrThrow("idade"))
                        dados.add("$nome - $idade anos")
                        listaIds.add(id)
                    } while (it.moveToNext())
                }
            }

            val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, dados)
            listViewDados.adapter = adapter
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao listar dados", Toast.LENGTH_SHORT).show()
        }
    }

    private fun inserirDados(nome: String, idade: Int) {
        try {
            bancoDados.execSQL(
                "INSERT INTO pessoas (nome, idade) VALUES (?, ?)",
                arrayOf(nome, idade)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao inserir dados", Toast.LENGTH_SHORT).show()
        }
    }

    private fun atualizarDados(id: Int, nome: String, idade: Int) {
        try {
            bancoDados.execSQL(
                "UPDATE pessoas SET nome = ?, idade = ? WHERE id = ?",
                arrayOf(nome, idade, id)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao atualizar registro", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deletarDados(id: Int) {
        try {
            bancoDados.execSQL(
                "DELETE FROM pessoas WHERE id = ?",
                arrayOf(id)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao deletar registro", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bancoDados.close()
    }
}
