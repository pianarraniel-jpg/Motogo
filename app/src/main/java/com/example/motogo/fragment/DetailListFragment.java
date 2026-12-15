package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.motogo.BaseNavHostActivity;
import com.example.motogo.R;
import com.example.motogo.adapter.DetailRowAdapter;
import com.example.motogo.ui.DetailRow;
import com.example.motogo.ui.NavTabAware;

import java.util.List;

/**
 * Shared base component for list screens hosted inside {@link BaseNavHostActivity}.
 */
public abstract class DetailListFragment extends Fragment
        implements AdapterView.OnItemClickListener, NavTabAware {

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvEmpty;
    private TextView btnHeaderAction;
    private ListView listView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_detail_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvTitle = view.findViewById(R.id.tvTitle);
        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        btnHeaderAction = view.findViewById(R.id.btnHeaderAction);
        listView = view.findViewById(R.id.listView);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getActivity() instanceof BaseNavHostActivity) {
                ((BaseNavHostActivity) getActivity()).navigateBack();
            }
        });

        loadRows();
    }

    /** Optional right-side header chip button (e.g. "+ Add" for motorcycles). */
    protected void showHeaderAction(String label, View.OnClickListener listener) {
        if (btnHeaderAction != null) {
            btnHeaderAction.setText(label);
            btnHeaderAction.setVisibility(View.VISIBLE);
            btnHeaderAction.setOnClickListener(listener);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            loadRows();
        }
    }

    /** Fills the header text and rows of the screen. */
    protected abstract void loadRows();

    protected void showRows(String title, String subtitle, List<DetailRow> rows,
                            String emptyMessage) {
        if (!isAdded()) {
            return;
        }
        tvTitle.setText(title);
        tvSubtitle.setText(subtitle);
        DetailRowAdapter adapter = new DetailRowAdapter(requireContext(), rows);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(this);
        boolean empty = rows.isEmpty();
        tvEmpty.setText(emptyMessage);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        listView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        // Lists that only show data do nothing on a tap.
    }

    protected static String dayLabel(int days) {
        return days == 1 ? "1 day" : days + " days";
    }
}
