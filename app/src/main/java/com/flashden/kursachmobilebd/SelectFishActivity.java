package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class SelectFishActivity extends AppCompatActivity {

    private FishSpeciesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_fish);

        Toolbar toolbar = findViewById(R.id.toolbar_select_fish);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        RecyclerView rvFish = findViewById(R.id.rv_fish_species);
        rvFish.setLayoutManager(new LinearLayoutManager(this));

        adapter = new FishSpeciesAdapter(FishDataUtil.getAllFishSpecies(), fishName -> {
            // Когда пользователь нажимает на рыбу
            Intent resultIntent = new Intent();
            resultIntent.putExtra("selected_fish", fishName);
            setResult(RESULT_OK, resultIntent);
            finish(); // Закрываем экран выбора
        });
        rvFish.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.search_view_fish);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                adapter.getFilter().filter(newText);
                return false;
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish(); // Закрываем активность по нажатию на стрелку "назад"
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}