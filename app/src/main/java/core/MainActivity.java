package core;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.tabs.TabLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

@SuppressWarnings("all")
public class MainActivity extends AppCompatActivity {

    // =====================================================
    // بخش ۱) کلاس‌های داده
    // =====================================================

    // یک آیتم منو
    static class Product {
        String key;        // نام انگلیسی (مثلاً espresso)
        String title;      // نام نمایشی فارسی
        String category;   // hot, cold, cake
        int price;         // قیمت به تومان
        int stock;         // موجودی انبار

        Product(String key, String title, String category, int price, int stock) {
            this.key = key;
            this.title = title;
            this.category = category;
            this.price = price;
            this.stock = stock;
        }
    }

    // یک ردیف از سفارش (آیتم + تعداد)
    static class OrderRow {
        Product product;
        int qty;

        OrderRow(Product product, int qty) {
            this.product = product;
            this.qty = qty;
        }
    }

    // اطلاعات مشتری
    static class Customer {
        String name;
        int table;
        String time;

        Customer(String name, int table, String time) {
            this.name = name;
            this.table = table;
            this.time = time;
        }
    }

    // =====================================================
    // بخش ۲) متغیرهای برنامه
    // =====================================================

    List<Product> products = new ArrayList<>();      // منوی کافه
    List<OrderRow> order = new ArrayList<>();        // سفارش فعلی
    List<Customer> customers = new ArrayList<>();    // مشتری‌های این نشست
    List<String> orderLines = new ArrayList<>();     // متن ردیف‌ها برای نمایش در لیست

    Map<String, Integer> sales = new HashMap<>();    // تعداد فروش هر آیتم
    Map<String, Integer> visits = new HashMap<>();   // تعداد مراجعه‌ی هر مشتری
    Map<String, Integer> codes = new HashMap<>();    // کد تخفیف → درصد

    int revenue = 0;          // کل درآمد
    int invoiceCount = 0;     // تعداد فاکتورها
    int wrongAttempts = 0;    // تعداد رمز اشتباه مدیر
    Product luckyProduct;     // پیشنهاد شانسی امروز

    Random random = new Random();
    SharedPreferences prefs;

    // اجزای صفحه
    TabLayout tabs;
    View pageOrder, pageMenu, pageReport, pageAdmin;
    Spinner spItem, spTable, spStock;
    EditText etName, etQty, etCode, etPass, etRestock;
    TextView tvMenu, tvReport, tvTotal, tvLucky;
    ArrayAdapter<String> orderAdapter;

    // =====================================================
    // بخش ۳) شروع برنامه
    // =====================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = getSharedPreferences("cafe", MODE_PRIVATE);

        findViews();
        createProducts();
        createCodes();
        loadData();          // باید بعد از ساخت منو باشد
        pickLuckyProduct();

        setupSpinners();
        setupOrderList();
        setupButtons();
        setupTabs();

        showPage(0);
        refreshOrder();
    }

    void findViews() {
        tabs = findViewById(R.id.tabs);
        pageOrder = findViewById(R.id.pageOrder);
        pageMenu = findViewById(R.id.pageMenu);
        pageReport = findViewById(R.id.pageReport);
        pageAdmin = findViewById(R.id.pageAdmin);

        spItem = findViewById(R.id.spItem);
        spTable = findViewById(R.id.spTable);
        spStock = findViewById(R.id.spStock);

        etName = findViewById(R.id.etName);
        etQty = findViewById(R.id.etQty);
        etCode = findViewById(R.id.etCode);
        etPass = findViewById(R.id.etPass);
        etRestock = findViewById(R.id.etRestock);

        tvMenu = findViewById(R.id.tvMenu);
        tvReport = findViewById(R.id.tvReport);
        tvTotal = findViewById(R.id.tvTotal);
        tvLucky = findViewById(R.id.lucky);
    }

    void createProducts() {
        products.add(new Product("espresso", "☕ اسپرسو", "hot", 60000, 20));
        products.add(new Product("latte", "🥛 لاته", "hot", 95000, 15));
        products.add(new Product("cappuccino", "☁️ کاپوچینو", "hot", 90000, 12));
        products.add(new Product("mocha", "🍫 موکا", "hot", 105000, 8));
        products.add(new Product("tea_masala", "🍵 چای ماسالا", "hot", 70000, 10));
        products.add(new Product("latte_iced", "🧊 آیس لاته", "cold", 100000, 10));
        products.add(new Product("lemonade", "🍋 لیموناد", "cold", 75000, 6));
        products.add(new Product("cheesecake", "🍰 چیزکیک", "cake", 120000, 5));
        products.add(new Product("brownie", "🍪 براونی", "cake", 85000, 2));
    }

    void createCodes() {
        codes.put("CAFE10", 10);
        codes.put("NEW15", 15);
        codes.put("VIP20", 20);
    }

    void pickLuckyProduct() {
        luckyProduct = products.get(random.nextInt(products.size()));
        tvLucky.setText("🎲 پیشنهاد شانسی امروز: " + luckyProduct.title + "  (۱۰٪ تخفیف اضافه)");
    }

    // =====================================================
    // بخش ۴) آماده‌سازی صفحه
    // =====================================================

    void setupSpinners() {
        // اسم نوشیدنی‌ها برای دو لیست کشویی
        List<String> titles = new ArrayList<>();
        for (Product p : products) {
            titles.add(p.title);
        }
        spItem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, titles));
        spStock.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, titles));

        // شماره‌ی میزها: ۱ تا ۸
        List<Integer> tables = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            tables.add(i);
        }
        spTable.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, tables));
    }

    void setupOrderList() {
        ListView listView = findViewById(R.id.lvOrder);
        orderAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, orderLines);
        listView.setAdapter(orderAdapter);
        // با لمس هر ردیف، پیام حذف نمایش داده می‌شود
        listView.setOnItemClickListener((parent, view, position, id) -> askToRemoveRow(position));
    }

    void setupButtons() {
        findViewById(R.id.btnAdd).setOnClickListener(v -> addItemToOrder());
        findViewById(R.id.btnPay).setOnClickListener(v -> checkout());
        findViewById(R.id.btnRestock).setOnClickListener(v -> restockByAdmin());
    }

    void setupTabs() {
        String[] names = {"سفارش", "منو و موجودی", "گزارش", "مدیر"};
        for (String name : names) {
            tabs.addTab(tabs.newTab().setText(name));
        }
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showPage(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    // فقط یکی از چهار صفحه دیده می‌شود
    void showPage(int index) {
        pageOrder.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        pageMenu.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        pageReport.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        pageAdmin.setVisibility(index == 3 ? View.VISIBLE : View.GONE);

        if (index == 1) {
            tvMenu.setText(buildMenuText());
        }
        if (index == 2) {
            tvReport.setText(buildReportText());
        }
    }

    // =====================================================
    // بخش ۵) ثبت سفارش
    // =====================================================

    void addItemToOrder() {
        Product product = products.get(spItem.getSelectedItemPosition());
        int qty = readNumber(etQty);

        // بررسی ورودی
        if (qty <= 0) {
            toast("تعداد باید عدد صحیح و بزرگ‌تر از صفر باشد");
            return;
        }
        // بررسی موجودی
        if (qty > product.stock) {
            toast("فقط " + product.stock + " عدد مانده");
            return;
        }

        product.stock = product.stock - qty;       // کم کردن از انبار
        order.add(new OrderRow(product, qty));
        etQty.setText("");
        refreshOrder();
    }

    void askToRemoveRow(int position) {
        new AlertDialog.Builder(this)
                .setMessage("این ردیف حذف شود؟")
                .setPositiveButton("بله", (dialog, which) -> removeRow(position))
                .setNegativeButton("نه", null)
                .show();
    }

    void removeRow(int position) {
        OrderRow row = order.remove(position);
        row.product.stock = row.product.stock + row.qty;    // موجودی برمی‌گردد
        refreshOrder();
    }

    // لیست و جمع کل را دوباره می‌سازد
    void refreshOrder() {
        orderLines.clear();
        for (OrderRow row : order) {
            int rowPrice = unitPrice(row.product) * row.qty;
            orderLines.add(row.product.title + " × " + row.qty + "   •   " + formatMoney(rowPrice));
        }
        orderAdapter.notifyDataSetChanged();
        tvTotal.setText("جمع: " + formatMoney(calculateTotal()) + " تومان");
    }

    // =====================================================
    // بخش ۶) قیمت و تخفیف
    // =====================================================

    boolean isHappyHour() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 14 && hour < 16;
    }

    // قیمت یک عدد، با ساعت شاد و پیشنهاد شانسی
    int unitPrice(Product product) {
        int price = product.price;
        if (isHappyHour() && product.category.equals("cold")) {
            price = price * 80 / 100;       // ۲۰٪ ارزان‌تر
        }
        if (product == luckyProduct) {
            price = price * 90 / 100;       // ۱۰٪ ارزان‌تر
        }
        return price;
    }

    int calculateTotal() {
        int total = 0;
        for (OrderRow row : order) {
            total = total + unitPrice(row.product) * row.qty;
        }
        return total;
    }

    // تخفیف پلکانی بر اساس جمع
    int getTierPercent(int total) {
        if (total > 200000) {
            return 10;
        } else if (total > 100000) {
            return 5;
        }
        return 0;
    }

    // درصد تخفیف کد (۰ اگر کد نداشته باشد)
    int getCodePercent(String code) {
        if (codes.containsKey(code)) {
            return codes.get(code);
        }
        return 0;
    }

    // فقط تخفیف بزرگ‌تر اعمال می‌شود
    int getDiscountPercent(int total, String code) {
        return Math.max(getTierPercent(total), getCodePercent(code));
    }

    int applyDiscount(int total, int percent) {
        return total - total * percent / 100;
    }

    int cheapestUnitPrice() {
        int cheapest = Integer.MAX_VALUE;
        for (OrderRow row : order) {
            cheapest = Math.min(cheapest, unitPrice(row.product));
        }
        return cheapest;
    }

    // =====================================================
    // بخش ۷) پرداخت و فاکتور
    // =====================================================

    void checkout() {
        String name = etName.getText().toString().trim();
        String code = etCode.getText().toString().trim().toUpperCase();

        // بررسی ورودی‌ها
        if (name.isEmpty()) {
            toast("نام مشتری را وارد کنید");
            return;
        }
        if (order.isEmpty()) {
            toast("سفارش خالی است");
            return;
        }
        if (!code.isEmpty() && !codes.containsKey(code)) {
            toast("کد تخفیف نامعتبر است");
            return;
        }

        // ساخت مشتری
        int table = (Integer) spTable.getSelectedItem();
        String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        Customer customer = new Customer(name, table, time);
        customers.add(customer);

        // امتیاز وفاداری: هر بار دهم یک نوشیدنی رایگان
        int visitCount = addToMap(visits, cleanKey(name), 1);
        int freeAmount = 0;
        if (visitCount % 10 == 0) {
            freeAmount = cheapestUnitPrice();
        }

        // محاسبه‌ی مبلغ
        int total = calculateTotal();
        int percent = getDiscountPercent(total, code);
        int finalPay = applyDiscount(total - freeAmount, percent);

        // ساخت فاکتور (قبل از خالی کردن سفارش)
        String invoice = buildInvoice(customer, total, freeAmount, percent, finalPay);

        // ثبت در آمار
        for (OrderRow row : order) {
            addToMap(sales, row.product.key, row.qty);
        }
        revenue = revenue + finalPay;
        invoiceCount = invoiceCount + 1;

        // چالش: برای خرید بالای ۳۰۰ هزار، کد تخفیف ۶ حرفی می‌دهیم
        if (finalPay > 300000) {
            String newCode = randomCode();
            codes.put(newCode, 10);
            invoice = invoice + "\n\n🎁 کد تخفیف بعدی شما: " + newCode + " (۱۰٪)";
        }

        saveData();

        new AlertDialog.Builder(this)
                .setTitle("🧾 فاکتور")
                .setMessage(invoice)
                .setPositiveButton("باشه", null)
                .show();

        // آماده شدن برای مشتری بعدی
        order.clear();
        etName.setText("");
        etCode.setText("");
        refreshOrder();
    }

    String buildInvoice(Customer customer, int total, int freeAmount, int percent, int finalPay) {
        String date = new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date());
        StringBuilder text = new StringBuilder();

        text.append("☕ کافه هوشمند\n");
        text.append("میز ").append(customer.table).append(" | ").append(customer.name).append("\n");
        text.append(date).append(" - ").append(customer.time).append("\n");
        text.append("--------------------\n");

        for (OrderRow row : order) {
            int rowPrice = unitPrice(row.product) * row.qty;
            text.append(row.product.title).append(" ×").append(row.qty)
                    .append("   ").append(formatMoney(rowPrice)).append("\n");
        }

        text.append("--------------------\n");
        text.append("جمع: ").append(formatMoney(total)).append("\n");
        if (freeAmount > 0) {
            text.append("🎉 نوشیدنی رایگان وفاداری: -").append(formatMoney(freeAmount)).append("\n");
        }
        text.append("تخفیف: ").append(percent).append("٪\n");
        text.append("مبلغ نهایی: ").append(formatMoney(finalPay)).append(" تومان");
        return text.toString();
    }

    // =====================================================
    // بخش ۸) صفحه‌ی منو و گزارش
    // =====================================================

    String buildMenuText() {
        StringBuilder text = new StringBuilder("☕ منو و موجودی\n");
        int number = 1;
        for (Product p : products) {
            text.append("\n").append(number).append(". ").append(p.title)
                    .append(" — ").append(formatMoney(p.price)).append(" تومان")
                    .append("\n     موجودی: ").append(p.stock);
            number++;
        }
        if (isHappyHour()) {
            text.append("\n\n🧊 ساعت شاد: نوشیدنی‌های سرد ۲۰٪ ارزان‌تر");
        }
        return text.toString();
    }

    String buildReportText() {
        if (invoiceCount == 0) {
            return "هنوز فاکتوری ثبت نشده است.";
        }

        StringBuilder text = new StringBuilder("📊 گزارش پایان روز\n");

        // درآمد و میانگین
        int average = revenue / invoiceCount;
        text.append("\nدرآمد: ").append(formatMoney(revenue)).append(" تومان");
        text.append("\nتعداد فاکتور: ").append(invoiceCount);
        text.append("\nمیانگین هر فاکتور: ").append(formatMoney(average));

        // پرفروش‌ها
        List<Product> sorted = new ArrayList<>(products);
        Collections.sort(sorted, (a, b) -> getSold(b) - getSold(a));    // از بیشتر به کمتر
        Product best = sorted.get(0);
        text.append("\n\nپرفروش: ").append(best.title).append(" (").append(getSold(best)).append(")");

        List<String> top3 = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            top3.add(sorted.get(i).title);
        }
        text.append("\n۳ برتر: ").append(joinNames(top3));

        // آیتم‌های فروش‌نرفته و کم‌موجود
        List<String> neverSold = new ArrayList<>();
        List<String> lowStock = new ArrayList<>();
        for (Product p : products) {
            if (getSold(p) == 0) {
                neverSold.add(p.title);
            }
            if (p.stock < 3) {
                lowStock.add(p.title + " (" + p.stock + ")");
            }
        }
        text.append("\nفروش نرفته: ").append(joinNames(neverSold));

        // فروش هر دسته
        int hot = 0, cold = 0, cake = 0;
        for (Product p : products) {
            if (p.category.equals("hot")) hot = hot + getSold(p);
            if (p.category.equals("cold")) cold = cold + getSold(p);
            if (p.category.equals("cake")) cake = cake + getSold(p);
        }
        text.append("\n\nفروش دسته‌ها → گرم: ").append(hot)
                .append(" | سرد: ").append(cold).append(" | کیک: ").append(cake);

        // مشتری‌ها
        int onTable5 = 0;
        Set<String> uniqueNames = new LinkedHashSet<>();
        for (Customer c : customers) {
            uniqueNames.add(c.name);
            if (c.table == 5) {
                onTable5++;
            }
        }
        text.append("\n\nمشتری‌های این نشست: ").append(customers.size());
        text.append("\nروی میز ۵: ").append(onTable5);
        text.append("\nنام‌ها: ").append(joinNames(uniqueNames));

        // هشدار انبار
        if (!lowStock.isEmpty()) {
            text.append("\n\n⚠️ کم‌موجود: ").append(joinNames(lowStock));
            text.append("\nبرای فردا سفارش بده");
        }
        return text.toString();
    }

    // تعداد فروش یک آیتم (اگر هیچ‌وقت فروش نرفته باشد ۰)
    int getSold(Product product) {
        if (sales.containsKey(product.key)) {
            return sales.get(product.key);
        }
        return 0;
    }

    // =====================================================
    // بخش ۹) شارژ انبار توسط مدیر
    // =====================================================

    void restockByAdmin() {
        String pass = etPass.getText().toString();

        if (!pass.equals("1405")) {
            wrongAttempts++;
            toast("رمز اشتباه است (" + wrongAttempts + " از ۳)");
            if (wrongAttempts >= 3) {
                wrongAttempts = 0;
                tabs.selectTab(tabs.getTabAt(0));      // بازگشت به صفحه‌ی سفارش
            }
            return;
        }

        int qty = readNumber(etRestock);
        if (qty <= 0) {
            toast("تعداد نامعتبر است");
            return;
        }

        Product product = products.get(spStock.getSelectedItemPosition());
        product.stock = product.stock + qty;

        wrongAttempts = 0;
        etPass.setText("");
        etRestock.setText("");
        saveData();
        toast("موجودی شارژ شد ✅");
    }

    // =====================================================
    // بخش ۱۰) ذخیره و بازیابی (SharedPreferences)
    // =====================================================
    // شکل ذخیره: "espresso=20;latte=15;"

    void saveData() {
        // موجودی انبار
        StringBuilder stockText = new StringBuilder();
        for (Product p : products) {
            stockText.append(p.key).append("=").append(p.stock).append(";");
        }

        prefs.edit()
                .putString("stock", stockText.toString())
                .putString("sales", mapToText(sales))
                .putString("visits", mapToText(visits))
                .putString("codes", mapToText(codes))
                .putInt("revenue", revenue)
                .putInt("invoices", invoiceCount)
                .apply();
    }

    void loadData() {
        // موجودی انبار
        Map<String, Integer> savedStock = new HashMap<>();
        textToMap(prefs.getString("stock", ""), savedStock);
        for (Product p : products) {
            if (savedStock.containsKey(p.key)) {
                p.stock = savedStock.get(p.key);
            }
        }

        textToMap(prefs.getString("sales", ""), sales);
        textToMap(prefs.getString("visits", ""), visits);
        textToMap(prefs.getString("codes", ""), codes);
        revenue = prefs.getInt("revenue", 0);
        invoiceCount = prefs.getInt("invoices", 0);
    }

    String mapToText(Map<String, Integer> map) {
        StringBuilder text = new StringBuilder();
        for (String key : map.keySet()) {
            text.append(key).append("=").append(map.get(key)).append(";");
        }
        return text.toString();
    }

    void textToMap(String text, Map<String, Integer> map) {
        String[] parts = text.split(";");
        for (String part : parts) {
            String[] pair = part.split("=");
            if (pair.length != 2) {
                continue;                       // ردیف خراب را رد می‌کنیم
            }
            try {
                map.put(pair[0], Integer.parseInt(pair[1]));
            } catch (NumberFormatException e) {
                // عدد خراب است؛ نادیده می‌گیریم تا برنامه کرش نکند
            }
        }
    }

    // =====================================================
    // بخش ۱۱) توابع کمکی
    // =====================================================

    // عدد را از کادر می‌خواند؛ اگر عدد نبود -۱ برمی‌گرداند
    int readNumber(EditText editText) {
        try {
            return Integer.parseInt(editText.getText().toString().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // مقدار را به کلید اضافه می‌کند و مقدار جدید را برمی‌گرداند
    int addToMap(Map<String, Integer> map, String key, int amount) {
        int oldValue = 0;
        if (map.containsKey(key)) {
            oldValue = map.get(key);
        }
        int newValue = oldValue + amount;
        map.put(key, newValue);
        return newValue;
    }

    // نام مشتری بدون کاراکترهایی که ذخیره را خراب می‌کنند
    String cleanKey(String name) {
        return name.toLowerCase().replace("=", "").replace(";", "");
    }

    String randomCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append((char) ('A' + random.nextInt(26)));
        }
        return code.toString();
    }

    String formatMoney(int value) {
        return String.format(Locale.US, "%,d", value);
    }

    String joinNames(Iterable<String> names) {
        String result = TextUtils.join("، ", names);
        return result.isEmpty() ? "—" : result;
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}