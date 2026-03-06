package model;

import java.awt.Color;

public class Category {
    private int    id;
    private String name;
    private String colorCode;

    public Category() {}

    public Category(int id, String name, String colorCode) {
        this.id        = id;
        this.name      = name;
        this.colorCode = colorCode;
    }

    public int    getId()        { return id; }
    public void   setId(int id)  { this.id = id; }
    public String getName()      { return name; }
    public void   setName(String name)       { this.name = name; }
    public String getColorCode()             { return colorCode; }
    public void   setColorCode(String code)  { this.colorCode = code; }

    public Color getColor() {
        try { return Color.decode(colorCode); }
        catch (Exception e) { return new Color(0, 120, 212); }
    }

    @Override public String toString() { return name; }
}
