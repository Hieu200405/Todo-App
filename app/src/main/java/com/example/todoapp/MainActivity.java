package com.example.todoapp;

import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.todoapp.adapter.TodoAdapter;
import com.example.todoapp.data.TodoContract;
import com.example.todoapp.data.TodoDbHelper;
import com.example.todoapp.model.Todo;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements TodoAdapter.OnTodoClickListener {

    private RecyclerView recyclerView;
    private TodoAdapter adapter;
    private List<Todo> todoList;
    private TodoDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize database helper
        dbHelper = new TodoDbHelper(this);

        // Setup RecyclerView
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        todoList = new ArrayList<>();
        adapter = new TodoAdapter(this, todoList, this);
        recyclerView.setAdapter(adapter);

        // Setup FAB
        FloatingActionButton fab = findViewById(R.id.fab);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAddTodoDialog();
            }
        });

        // Load todos from database
        loadTodos();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_new) {
            showAddTodoDialog();
            return true;
        } else if (id == R.id.menu_delete) {
            deleteAllTodos();
            return true;
        } else if (id == R.id.menu_select_all) {
            selectAllTodos();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showAddTodoDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Todo");

        View view = getLayoutInflater().inflate(R.layout.dialog_todo, null);
        final android.widget.EditText etTitle = view.findViewById(R.id.etTitle);
        final android.widget.EditText etDescription = view.findViewById(R.id.etDescription);

        builder.setView(view);

        builder.setPositiveButton("Add", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                if (!title.isEmpty()) {
                    addTodo(title, description);
                } else {
                    Toast.makeText(MainActivity.this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showEditTodoDialog(final int position) {
        Todo todo = todoList.get(position);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Todo");

        View view = getLayoutInflater().inflate(R.layout.dialog_todo, null);
        final android.widget.EditText etTitle = view.findViewById(R.id.etTitle);
        final android.widget.EditText etDescription = view.findViewById(R.id.etDescription);

        etTitle.setText(todo.getTitle());
        etDescription.setText(todo.getDescription());

        builder.setView(view);

        builder.setPositiveButton("Update", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                if (!title.isEmpty()) {
                    updateTodo(position, title, description);
                } else {
                    Toast.makeText(MainActivity.this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void addTodo(String title, String description) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        android.content.ContentValues values = new android.content.ContentValues();
        values.put(TodoContract.TodoEntry.COLUMN_NAME_TITLE, title);
        values.put(TodoContract.TodoEntry.COLUMN_NAME_DESCRIPTION, description);

        long newRowId = db.insert(TodoContract.TodoEntry.TABLE_NAME, null, values);

        if (newRowId != -1) {
            loadTodos();
            Toast.makeText(this, "Todo added successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Error adding todo", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateTodo(int position, String title, String description) {
        Todo todo = todoList.get(position);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        android.content.ContentValues values = new android.content.ContentValues();
        values.put(TodoContract.TodoEntry.COLUMN_NAME_TITLE, title);
        values.put(TodoContract.TodoEntry.COLUMN_NAME_DESCRIPTION, description);

        String selection = TodoContract.TodoEntry._ID + " = ?";
        String[] selectionArgs = { String.valueOf(todo.getId()) };

        int count = db.update(TodoContract.TodoEntry.TABLE_NAME, values, selection, selectionArgs);

        if (count > 0) {
            loadTodos();
            Toast.makeText(this, "Todo updated successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Error updating todo", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteTodo(int position) {
        Todo todo = todoList.get(position);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String selection = TodoContract.TodoEntry._ID + " = ?";
        String[] selectionArgs = { String.valueOf(todo.getId()) };

        int deletedRows = db.delete(TodoContract.TodoEntry.TABLE_NAME, selection, selectionArgs);

        if (deletedRows > 0) {
            todoList.remove(position);
            adapter.notifyItemRemoved(position);
            Toast.makeText(this, "Todo deleted successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Error deleting todo", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteAllTodos() {
        if (todoList.isEmpty()) {
            Toast.makeText(this, "No todos to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete All Todos")
                .setMessage("Are you sure you want to delete all todos?")
                .setPositiveButton("Delete All", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        SQLiteDatabase db = dbHelper.getWritableDatabase();
                        int deletedRows = db.delete(TodoContract.TodoEntry.TABLE_NAME, null, null);

                        if (deletedRows > 0) {
                            todoList.clear();
                            adapter.notifyDataSetChanged();
                            Toast.makeText(MainActivity.this, "All todos deleted", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(MainActivity.this, "Error deleting todos", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadTodos() {
        try {
            if (todoList == null) {
                todoList = new ArrayList<>();
            }
            todoList.clear();

            SQLiteDatabase db = dbHelper.getReadableDatabase();

            String[] projection = {
                    TodoContract.TodoEntry._ID,
                    TodoContract.TodoEntry.COLUMN_NAME_TITLE,
                    TodoContract.TodoEntry.COLUMN_NAME_DESCRIPTION,
                    TodoContract.TodoEntry.COLUMN_NAME_COMPLETED,
                    TodoContract.TodoEntry.COLUMN_NAME_TIMESTAMP
            };

            String sortOrder = TodoContract.TodoEntry.COLUMN_NAME_TIMESTAMP + " DESC";

            Cursor cursor = db.query(
                    TodoContract.TodoEntry.TABLE_NAME,
                    projection,
                    null,
                    null,
                    null,
                    null,
                    sortOrder
            );

            while (cursor.moveToNext()) {
                try {
                    Todo todo = new Todo();
                    int idIndex = cursor.getColumnIndex(TodoContract.TodoEntry._ID);
                    int titleIndex = cursor.getColumnIndex(TodoContract.TodoEntry.COLUMN_NAME_TITLE);
                    int descIndex = cursor.getColumnIndex(TodoContract.TodoEntry.COLUMN_NAME_DESCRIPTION);
                    int completedIndex = cursor.getColumnIndex(TodoContract.TodoEntry.COLUMN_NAME_COMPLETED);
                    int timestampIndex = cursor.getColumnIndex(TodoContract.TodoEntry.COLUMN_NAME_TIMESTAMP);

                    if (idIndex != -1) todo.setId(cursor.getInt(idIndex));
                    if (titleIndex != -1) todo.setTitle(cursor.getString(titleIndex));
                    if (descIndex != -1) todo.setDescription(cursor.getString(descIndex));
                    if (completedIndex != -1) todo.setCompleted(cursor.getInt(completedIndex) == 1);
                    if (timestampIndex != -1) todo.setTimestamp(cursor.getString(timestampIndex));

                    todoList.add(todo);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            cursor.close();

            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error loading todos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateTodoStatus(int position, boolean isCompleted) {
        try {
            if (todoList == null || position < 0 || position >= todoList.size()) {
                return;
            }

            Todo todo = todoList.get(position);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            android.content.ContentValues values = new android.content.ContentValues();
            values.put(TodoContract.TodoEntry.COLUMN_NAME_COMPLETED, isCompleted ? 1 : 0);

            String selection = TodoContract.TodoEntry._ID + " = ?";
            String[] selectionArgs = { String.valueOf(todo.getId()) };

            db.update(TodoContract.TodoEntry.TABLE_NAME, values, selection, selectionArgs);

            // Update local list
            todo.setCompleted(isCompleted);
            if (adapter != null) {
                adapter.notifyItemChanged(position);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void selectAllTodos() {
        // Mark all as completed
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        android.content.ContentValues values = new android.content.ContentValues();
        values.put(TodoContract.TodoEntry.COLUMN_NAME_COMPLETED, 1);

        int count = db.update(TodoContract.TodoEntry.TABLE_NAME, values, null, null);

        if (count > 0) {
            loadTodos();
            Toast.makeText(this, "All todos marked as completed", Toast.LENGTH_SHORT).show();
        }
    }

    // Interface methods from TodoAdapter.OnTodoClickListener
    @Override
    public void onTodoClick(int position) {
        // Optional: Show details or edit on click
    }

    @Override
    public void onTodoLongClick(int position) {
        // Item long click handled by context menu
    }

    @Override
    public void onEditClick(int position) {
        showEditTodoDialog(position);
    }

    @Override
    public void onDeleteClick(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Todo")
                .setMessage("Are you sure you want to delete this todo?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteTodo(position);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onStatusChange(int position, boolean isCompleted) {
        updateTodoStatus(position, isCompleted);
    }
}