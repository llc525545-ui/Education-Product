package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.Category;

import java.util.List;

public class CategoryDAO extends BaseDAO {

    public List<Category> getAll() {
        return query("SELECT CategoryID, CategoryName FROM Categories ORDER BY CategoryName", NO_PARAMS,
                rs -> new Category(rs.getInt("CategoryID"), rs.getString("CategoryName")),
                "Не удалось загрузить категории");
    }

    public void add(Category cat) {
        update("INSERT INTO Categories (CategoryName) VALUES (?)",
                ps -> ps.setString(1, cat.getCategoryName()), "Не удалось добавить категорию");
    }

    public void update(Category cat) {
        update("UPDATE Categories SET CategoryName = ? WHERE CategoryID = ?", ps -> {
            ps.setString(1, cat.getCategoryName());
            ps.setInt(2, cat.getCategoryID());
        }, "Не удалось изменить категорию");
    }

    public void delete(int id) {
        update("DELETE FROM Categories WHERE CategoryID = ?", ps -> ps.setInt(1, id),
                "Не удалось удалить категорию");
    }
}
