package com.example.myapplication;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.text.Editable;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ViewDetailActivity extends AppCompatActivity {

    private static final String TAG = "ViewDetailActivity";
    private PrescriptionRepository prescriptionRepository;
    private MedicationRepository medicationRepository;
    private Prescription_ViewRepository prescription_viewRepository;

    private MedicineTableRepository medicineTableRepository;

    private MedicineNameRepository medicineNameRepository;

    private List<String> medicineNames = new ArrayList<>(); // 자동완성 후보
    private List<MedicineName> nameList = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private DatabaseHelper dbHelper;

    private boolean se_existence;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_detail);

        prescriptionRepository = new PrescriptionRepository(getApplication());
        medicationRepository = new MedicationRepository(getApplication());
        prescription_viewRepository = new Prescription_ViewRepository(getApplication());
        medicineTableRepository = new MedicineTableRepository(getApplication());
        medicineNameRepository = new MedicineNameRepository(getApplication());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 자동완성 목록 로드
        new Thread(() -> {
            nameList = medicineNameRepository.getAllMedicineNames();
            runOnUiThread(() -> {
                for (MedicineName name : nameList) medicineNames.add(name.getName());
                adapter = new ArrayAdapter<>( // ★ UI 스레드에서 어댑터 생성
                        ViewDetailActivity.this,
                        android.R.layout.simple_dropdown_item_1line,
                        medicineNames
                );
            });
        }).start();

        long prescriptionId = getIntent().getLongExtra("prescription_id", -1);

        LinearLayout medicationContainer = findViewById(R.id.medicationContainer);
        Button prescriptiondeleteButton = findViewById(R.id.delete);

        if (prescriptionId != -1) {
            new Thread(() -> {
                List<View> medicationFrames = new ArrayList<>();
                List<Prescription_View> prescriptionViews = prescription_viewRepository.getMedicationsForPrescription(prescriptionId);

                // ★ View 찾기는 가능하지만, setText 등 UI 수정은 반드시 runOnUiThread에서!
                TextView viewprescriptionId = findViewById(R.id.prescriptionId);
                TextView prescriptionDate = findViewById(R.id.prescriptionDate);
                TextView prescriptionDuration = findViewById(R.id.prescriptionDuration);
                Prescription prescription = prescriptionRepository.getPrescriptionById(prescriptionId);

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy년 MM월 dd일 (E)", Locale.KOREAN);

                runOnUiThread(() -> { // ★ UI 수정 안전하게
                    viewprescriptionId.setText("처방전 ID: " + prescriptionId);
                    if (prescription != null && prescription.getDate() != null) {
                        prescriptionDate.setText("등록 일자: " + sdf.format(prescription.getDate()));
                    } else {
                        prescriptionDate.setText("등록 일자: -");
                    }
                    prescriptionDuration.setText("복용 기간: " + (prescription != null ? prescription.getDuration() : "-"));
                });

                for (Prescription_View prescriptionView : prescriptionViews) {
                    long medicationId = prescriptionView.getMedication_id();
                    Medication medication = medicationRepository.getMedicationById(medicationId);

                    if (medication != null) {
                        // 아이템 inflate는 어느 스레드에서도 가능하지만,
                        // 내부 View에 값 채우기는 UI 스레드에서 처리하는 게 안전함.
                        View medicationFrame = LayoutInflater.from(ViewDetailActivity.this)
                                .inflate(R.layout.medication_view_frame, medicationContainer, false);

                        // 내부 View 참조
                        TextView Text1 = medicationFrame.findViewById(R.id.medicationName);
                        TextView nameText = medicationFrame.findViewById(R.id.viewmedicationName);
                        TextView Text2 = medicationFrame.findViewById(R.id.medicationDosage);
                        TextView dosageText = medicationFrame.findViewById(R.id.viewmedicationDosage);
                        TextView Text3 = medicationFrame.findViewById(R.id.medicationFrequency);
                        TextView frequencyText = medicationFrame.findViewById(R.id.viewmedicationFrequency);
                        TextView Text4 = medicationFrame.findViewById(R.id.medicationIngredients);
                        TextView ingredientsText = medicationFrame.findViewById(R.id.viewmedicationIngredients);
                        TextView Text5 = medicationFrame.findViewById(R.id.medicationAppearance);
                        TextView appearanceText = medicationFrame.findViewById(R.id.viewmedicationAppearance);
                        TextView Text6 = medicationFrame.findViewById(R.id.medicationEffects);
                        TextView effectsText = medicationFrame.findViewById(R.id.viewmedicationEffects);
                        TextView Text7 = medicationFrame.findViewById(R.id.medicationCaution);
                        TextView cautionText = medicationFrame.findViewById(R.id.viewmedicationCaution);
                        TextView Text8 = medicationFrame.findViewById(R.id.medicationMemo);
                        TextView memoText = medicationFrame.findViewById(R.id.viewmedicationMemo);
                        TextView Text9 = medicationFrame.findViewById(R.id.medicationSideeffect);
                        TextView sideeffctText = medicationFrame.findViewById(R.id.viewmedicationSideeffect);
                        TextView Text10 = medicationFrame.findViewById(R.id.medicationSe_existence);
                        TextView se_existenceText = medicationFrame.findViewById(R.id.viewmedicationSe_existence);

                        // ★ UI 채우기
                        runOnUiThread(() -> {
                            nameText.setText(nz(medication.getName()));
                            dosageText.setText(String.valueOf(medication.getDosage()));
                            frequencyText.setText(String.valueOf(medication.getFrequency()));
                            ingredientsText.setText(nz(medication.getIngredients()));
                            appearanceText.setText(nz(medication.getAppearance()));
                            effectsText.setText(nz(medication.getEffects()));
                            cautionText.setText(nz(medication.getCaution()));
                            memoText.setText(nz(medication.getMemo()));
                            sideeffctText.setText(nz(medication.getSideeffct()));

                            // ★ true/false 대신 있음/없음
                            boolean se = medication.getSe_existence();
                            se_existenceText.setText(se ? "있음" : "없음");
                            if (se) {
                                se_existenceText.setTextColor(Color.RED);
                            } else {
                                int color = ContextCompat.getColor(ViewDetailActivity.this, R.color.textPrimary);
                                se_existenceText.setTextColor(color);
                            }
                        });

                        // 버튼들
                        Button editButton = medicationFrame.findViewById(R.id.editButton);
                        Button deleteButton = medicationFrame.findViewById(R.id.deleteButton);

                        editButton.setOnClickListener(v -> runOnUiThread(() -> {
                            View editView = LayoutInflater.from(ViewDetailActivity.this)
                                    .inflate(R.layout.medication_frame, null);

                            AutoCompleteTextView nameEdit = editView.findViewById(R.id.editmedicationName);

                            // ★ adapter가 아직 준비 안 되었으면 빈 어댑터라도 연결
                            if (adapter == null) {
                                adapter = new ArrayAdapter<>(
                                        ViewDetailActivity.this,
                                        android.R.layout.simple_dropdown_item_1line,
                                        new ArrayList<>()
                                );
                            }
                            nameEdit.setAdapter(adapter);
                            nameEdit.setThreshold(1);

                            // 편집 다이얼로그에서 숨길 항목들
                            editView.findViewById(R.id.medicationIngredients).setVisibility(View.GONE);
                            editView.findViewById(R.id.viewmedicationIngredients).setVisibility(View.GONE);
                            editView.findViewById(R.id.medicationAppearance).setVisibility(View.GONE);
                            editView.findViewById(R.id.viewmedicationAppearance).setVisibility(View.GONE);
                            editView.findViewById(R.id.medicationEffects).setVisibility(View.GONE);
                            editView.findViewById(R.id.viewmedicationEffects).setVisibility(View.GONE);
                            editView.findViewById(R.id.medicationCaution).setVisibility(View.GONE);
                            editView.findViewById(R.id.viewmedicationCaution).setVisibility(View.GONE);

                            EditText dosageEdit = editView.findViewById(R.id.editmedicationDosage);
                            EditText freqencyEdit = editView.findViewById(R.id.editmedicationFrequency);

                            nameEdit.setText(medication.getName());
                            dosageEdit.setText(String.valueOf(medication.getDosage()));
                            freqencyEdit.setText(String.valueOf(medication.getFrequency()));

                            AlertDialog dialog = new AlertDialog.Builder(ViewDetailActivity.this)
                                    .setTitle("의약품 정보 수정")
                                    .setView(editView)
                                    .setPositiveButton("수정", null)
                                    .setNegativeButton("취소", null)
                                    .create();

                            dialog.setOnShowListener(di -> {
                                Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                                positiveButton.setOnClickListener(btn -> {
                                    String name = nz(nameEdit.getText().toString()).trim();
                                    if (name.isEmpty()) {
                                        Toast.makeText(ViewDetailActivity.this, "의약품 이름이 비어있습니다", Toast.LENGTH_SHORT).show();
                                        return;
                                    }

                                    new Thread(() -> {
                                        String n_name = CommonMethod.normalizeWord(name);
                                        MedicineTable toEdit = medicineTableRepository.getMedicationByName(n_name);

                                        // ★ null-safe: 참조 테이블이 없을 때는 기존 값 유지
                                        medication.setName(name);
                                        medication.setDosage(CommonMethod.parseInteger(nz(dosageEdit.getText().toString())));
                                        medication.setFrequency(CommonMethod.parseInteger(nz(freqencyEdit.getText().toString())));
                                        if (toEdit != null) {
                                            medication.setIngredients(nz(toEdit.getIngredients()));
                                            medication.setAppearance(nz(toEdit.getAppearance()));
                                            medication.setEffects(nz(toEdit.getEffects()));
                                            medication.setCaution(nz(toEdit.getCaution()));
                                        }

                                        medicationRepository.update(medication);

                                        runOnUiThread(() -> {
                                            nameText.setText(nz(medication.getName()));
                                            dosageText.setText(String.valueOf(medication.getDosage()));
                                            frequencyText.setText(String.valueOf(medication.getFrequency()));
                                            ingredientsText.setText(nz(medication.getIngredients()));
                                            appearanceText.setText(nz(medication.getAppearance()));
                                            effectsText.setText(nz(medication.getEffects()));
                                            cautionText.setText(nz(medication.getCaution()));
                                            dialog.dismiss();
                                        });
                                    }).start();
                                });
                            });

                            dialog.show();
                        }));

                        deleteButton.setOnClickListener(v -> runOnUiThread(() -> {
                            new AlertDialog.Builder(ViewDetailActivity.this)
                                    .setTitle("의약품 정보 삭제")
                                    .setMessage("정말로 삭제하시겠습니까?")
                                    .setPositiveButton("삭제", (dialog, which) -> {
                                        new Thread(() -> {
                                            prescription_viewRepository.deleteByAllKey(prescriptionId, medication.getId());
                                            medicationRepository.delete(medication);

                                            List<Prescription_View> remaining = prescription_viewRepository.getMedicationsForPrescription(prescriptionId);

                                            if (remaining.isEmpty()) {
                                                Prescription p = prescriptionRepository.getPrescriptionById(prescriptionId);
                                                if (p != null) prescriptionRepository.delete(p);
                                                runOnUiThread(() -> {
                                                    Toast.makeText(this, "의약품이 모두 삭제되어 처방전도 삭제하였습니다!", Toast.LENGTH_SHORT).show();
                                                    setResult(RESULT_OK, new Intent().putExtra("prescriptionDeleted", true));
                                                    finish();
                                                });
                                            } else {
                                                runOnUiThread(() -> {
                                                    setResult(RESULT_OK, new Intent().putExtra("medicationDeleted", true));
                                                    Toast.makeText(this, "의약품을 삭제하였습니다!", Toast.LENGTH_SHORT).show();
                                                    medicationContainer.removeView(medicationFrame);
                                                });
                                            }
                                        }).start();
                                    })
                                    .setNegativeButton("취소", null)
                                    .show();
                        }));



                        medicationFrames.add(medicationFrame);
                    }
                }

                runOnUiThread(() -> {
                    for (View frame : medicationFrames) {
                        medicationContainer.addView(frame);
                    }
                });

            }).start();

            prescriptiondeleteButton.setOnClickListener(v -> {
                new AlertDialog.Builder(ViewDetailActivity.this)
                        .setTitle("처방전 삭제")
                        .setMessage("이 처방전과 포함된 의약품을 삭제합니다.")
                        .setPositiveButton("삭제", (dialog, which) -> {
                            new Thread(() -> {
                                List<Prescription_View> meds = prescription_viewRepository.getMedicationsForPrescription(prescriptionId);
                                for (Prescription_View pv : meds) {
                                    long mid = pv.getMedication_id();
                                    prescription_viewRepository.deleteByAllKey(prescriptionId, mid);
                                    Medication med = medicationRepository.getMedicationById(mid);
                                    if (med != null) medicationRepository.delete(med);
                                }
                                prescriptionRepository.deletePrescriptionById(prescriptionId);
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "처방전을 삭제하였습니다!", Toast.LENGTH_SHORT).show();
                                    setResult(RESULT_OK, new Intent().putExtra("prescriptionDeleted", true));
                                    finish();
                                });
                            }).start();
                        })
                        .setNegativeButton("취소", null)
                        .show();
            });
        }
    }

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

    // ★ null -> "" 보정 유틸
    private String nz(String s) {
        return s == null ? "" : s;
    }
}
