package com.example.myapplication;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddPrescriptionActivity extends AppCompatActivity {

    private static final String TAG = "AddPrescriptionActivity";

    // Repositories
    private PrescriptionRepository prescriptionRepository;
    private MedicationRepository medicationRepository;
    private Prescription_ViewRepository prescription_viewRepository;
    private MedicineTableRepository medicineTableRepository;
    private MedicineNameRepository medicineNameRepository;

    // 자동완성
    private final List<String> medicineNames = new ArrayList<>();
    private ArrayAdapter<String> adapter; // ★ 전역 어댑터 (null-safe 처리)

    // OCR에서 넘어온 이름들
    private ArrayList<String> ocrMedicineNames = new ArrayList<>();

    // 날짜
    private Calendar regDate;

    // View refs
    private LinearLayout medicationContainer;
    private ScrollView scrollView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_prescription);

        // 레포지토리
        prescriptionRepository = new PrescriptionRepository(getApplication());
        medicationRepository = new MedicationRepository(getApplication());
        prescription_viewRepository = new Prescription_ViewRepository(getApplication());
        medicineTableRepository = new MedicineTableRepository(getApplication());
        medicineNameRepository = new MedicineNameRepository(getApplication());

        // 시스템 인셋
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        medicationContainer = findViewById(R.id.medicationContainer);
        scrollView = findViewById(R.id.scrollView);

        // ★ 어댑터는 비어 있어도 먼저 준비 → NPE 방지
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, medicineNames);

        // 자동완성 데이터 로드
        new Thread(() -> {
            List<MedicineName> all = medicineNameRepository.getAllMedicineNames();
            runOnUiThread(() -> {
                for (MedicineName mn : all) {
                    medicineNames.add(mn.getName());
                }
                adapter.notifyDataSetChanged();
            });
        }).start();

        // OCR에서 넘어온 이름 리스트
        ArrayList<String> incoming = getIntent().getStringArrayListExtra("medicine_names");
        if (incoming != null) ocrMedicineNames = incoming;

        // ★ OCR로 넘어온 의약품들 카드 자동 생성
        if (!ocrMedicineNames.isEmpty()) {
            for (String rawName : ocrMedicineNames) {
                inflateMedicationCard(rawName); // 이름 프리필
            }
            // 맨 아래로 스크롤
            scrollToBottom();
        }

        // 의약품 추가 버튼
        Button medicationAdd = findViewById(R.id.button_medicationAdd);
        medicationAdd.setOnClickListener(v -> {
            inflateMedicationCard(null); // 빈 카드
            scrollToBottom();
        });

        // 등록 일자 버튼
        regDate = Calendar.getInstance();
        Button regDateButton = findViewById(R.id.editRegDate);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREAN);
        regDateButton.setText("등록 일자: " + sdf.format(regDate.getTime()));
        regDateButton.setOnClickListener(v -> showDatePicker(regDate, regDateButton, "등록 일자: "));

        // 처방전 등록
        Button prescriptionRegister = findViewById(R.id.button_prescriptionRegister);
        prescriptionRegister.setOnClickListener(v -> onRegister());
    }

    // ★ 카드 1개 inflate + 바인딩
    private void inflateMedicationCard(String prefillName) {
        View card = LayoutInflater.from(this).inflate(R.layout.medication_frame, medicationContainer, false);

        AutoCompleteTextView nameEditText = card.findViewById(R.id.editmedicationName);
        EditText dosageEditText = card.findViewById(R.id.editmedicationDosage);
        EditText frequencyEditText = card.findViewById(R.id.editmedicationFrequency);
        TextView vIng = card.findViewById(R.id.viewmedicationIngredients);
        TextView vApp = card.findViewById(R.id.viewmedicationAppearance);
        TextView vEff = card.findViewById(R.id.viewmedicationEffects);
        TextView vCau = card.findViewById(R.id.viewmedicationCaution);

        // 자동완성 연결
        nameEditText.setAdapter(adapter);
        nameEditText.setThreshold(1);

        // ★ 이름 변경될 때마다 성분/제형/효과/주의 조회해서 채우기
        nameEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String input = s.toString().trim();
                if (input.isEmpty()) {
                    vIng.setText(""); vApp.setText(""); vEff.setText(""); vCau.setText("");
                    return;
                }
                String normalized = CommonMethod.normalizeWord(input);
                new Thread(() -> {
                    MedicineTable mt = medicineTableRepository.getMedicationByName(normalized);
                    runOnUiThread(() -> {
                        if (mt != null) {
                            vIng.setText(nz(mt.getIngredients()));
                            vApp.setText(nz(mt.getAppearance()));
                            vEff.setText(nz(mt.getEffects()));
                            vCau.setText(nz(mt.getCaution()));
                        } else {
                            vIng.setText(""); vApp.setText(""); vEff.setText(""); vCau.setText("");
                        }
                    });
                }).start();
            }
        });

        // ★ OCR에서 온 이름이 있으면 프리필 + 즉시 정보 채우기
        if (prefillName != null && !prefillName.trim().isEmpty()) {
            String showName = prefillName.trim();
            nameEditText.setText(showName);
            nameEditText.setSelection(showName.length()); // 커서 끝으로
            String normalized = CommonMethod.normalizeWord(showName);
            new Thread(() -> {
                MedicineTable mt = medicineTableRepository.getMedicationByName(normalized);
                runOnUiThread(() -> {
                    if (mt != null) {
                        vIng.setText(nz(mt.getIngredients()));
                        vApp.setText(nz(mt.getAppearance()));
                        vEff.setText(nz(mt.getEffects()));
                        vCau.setText(nz(mt.getCaution()));
                    } else {
                        vIng.setText(""); vApp.setText(""); vEff.setText(""); vCau.setText("");
                    }
                });
            }).start();
        }

        // 길게 눌러 카드 삭제(선택)
        card.setOnLongClickListener(v -> {
            medicationContainer.removeView(card);
            Toast.makeText(this, "의약품 입력 카드를 삭제했습니다.", Toast.LENGTH_SHORT).show();
            return true;
        });

        medicationContainer.addView(card);
    }

    // ★ 등록 버튼 로직: 모든 카드 값 수집 → 검증 → 저장
    private void onRegister() {
        EditText durationEditText = findViewById(R.id.editDuration);
        String durationStr = durationEditText.getText().toString().trim();
        int duration = CommonMethod.parseInteger(durationStr);

        if (durationStr.isEmpty() || duration <= 0) {
            Toast.makeText(this, "복용 일수를 입력해 주세요", Toast.LENGTH_SHORT).show();
            return;
        }

        int count = medicationContainer.getChildCount();
        if (count == 0) {
            Toast.makeText(this, "의약품을 한 개 이상 추가해 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Medication> meds = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            View frame = medicationContainer.getChildAt(i);

            AutoCompleteTextView nameEditText = frame.findViewById(R.id.editmedicationName);
            EditText dosageEditText = frame.findViewById(R.id.editmedicationDosage);
            EditText frequencyEditText = frame.findViewById(R.id.editmedicationFrequency);
            TextView vIng = frame.findViewById(R.id.viewmedicationIngredients);
            TextView vApp = frame.findViewById(R.id.viewmedicationAppearance);
            TextView vEff = frame.findViewById(R.id.viewmedicationEffects);
            TextView vCau = frame.findViewById(R.id.viewmedicationCaution);

            String name = nz(nameEditText.getText().toString()).trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "빈 의약품 이름이 있습니다", Toast.LENGTH_SHORT).show();
                return;
            }

            int dosage = CommonMethod.parseInteger(nz(dosageEditText.getText().toString()).trim());
            int frequency = CommonMethod.parseInteger(nz(frequencyEditText.getText().toString()).trim());

            // ★ 최소 검증(원하면 더 강하게)
            if (dosage <= 0) {
                Toast.makeText(this, "투약량을 올바르게 입력해 주세요", Toast.LENGTH_SHORT).show();
                return;
            }
            if (frequency <= 0) {
                Toast.makeText(this, "복용 횟수를 올바르게 입력해 주세요", Toast.LENGTH_SHORT).show();
                return;
            }

            Medication m = new Medication();
            m.setName(name);
            m.setDosage(dosage);
            m.setFrequency(frequency);
            m.setIngredients(nz(vIng.getText().toString()));
            m.setAppearance(nz(vApp.getText().toString()));
            m.setEffects(nz(vEff.getText().toString()));
            m.setCaution(nz(vCau.getText().toString()));
            m.setMemo(null);
            m.setSideeffct(null);
            m.setSe_existence(false);
            meds.add(m);
        }

        // 처방전/의약품 저장 (레포지토리 구현에 따라 백그라운드에서 동작한다고 가정)
        Date selectedDate = regDate.getTime();
        Prescription prescription = new Prescription(selectedDate);
        prescription.setDuration(duration);

        long prescriptionId = prescriptionRepository.insert(prescription);
        for (Medication med : meds) {
            long medicationId = medicationRepository.insert(med);
            Prescription_View relation = new Prescription_View((int) prescriptionId, (int) medicationId);
            prescription_viewRepository.insert(relation);
        }

        Toast.makeText(this, "처방전이 등록되었습니다!", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void scrollToBottom() {
        if (scrollView == null) return;
        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void showDatePicker(Calendar target, Button button, String prefix) {
        int year = target.get(Calendar.YEAR);
        int month = target.get(Calendar.MONTH);
        int day = target.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            target.set(y, m, d);
            button.setText(prefix + y + "-" + (m + 1) + "-" + d);
        }, year, month, day);

        dialog.show();
    }

    // (네 CommonMethod.normalizeWord 를 주로 사용하므로 여긴 보조용)
    private String normalizeMedicineName(String name) {
        if (name == null) return "";
        name = name.trim();
        name = name.replaceAll("\\(.*?\\)", "").trim();
        name = name.replaceAll("_.*$", "").trim();
        name = name.replaceAll("\\s+", " ").trim();
        name = name.replaceAll("\\d.*$", "").trim();
        name = name.replaceAll("[^가-힣a-zA-Z]", "").trim();
        name = name.replaceAll("_$", "").trim();
        Log.d(TAG, "정규화된 약품명: " + name);
        return name;
    }

    private String nz(String s) { return s == null ? "" : s; }
}
