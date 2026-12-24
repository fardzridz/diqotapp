//! Utilitas riset manual untuk add-on:
//! `cargo run -p diqot-downloader-addon --example cli -- probe <url>`
//! `cargo run -p diqot-downloader-addon --example cli -- download <url> <formatIds> <outDir> [mode]`

use std::time::Instant;

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    match args.first().map(String::as_str) {
        Some("probe") => {
            let url = args.get(1).cloned().unwrap_or_default();
            let started = Instant::now();
            let result = diqot_downloader_addon::probe_json(&url);
            println!("{}", result);
            eprintln!("probe selesai dalam {:?}", started.elapsed());
        }
        Some("download") => {
            let url = args.get(1).cloned().unwrap_or_default();
            let ids: Vec<String> = args
                .get(2)
                .cloned()
                .unwrap_or_default()
                .split(',')
                .filter(|s| !s.trim().is_empty())
                .map(|s| s.trim().to_string())
                .collect();
            let out_dir = args.get(3).cloned().unwrap_or_else(|| "out".to_string());
            let mode = args.get(4).cloned().unwrap_or_else(|| "both".to_string());
            let request = serde_json::json!({
                "url": url,
                "mode": mode,
                "formatIds": ids,
            })
            .to_string();
            let started = Instant::now();
            let mut last_report = 0u64;
            let result = diqot_downloader_addon::download_json(&request, &out_dir, move |done, total| {
                let percent = if total > 0 { done * 100 / total } else { 0 };
                if percent >= last_report + 10 || done == total {
                    last_report = percent;
                    eprintln!("progress {percent}% ({done}/{total})");
                }
                true
            });
            println!("{}", result);
            eprintln!("download selesai dalam {:?}", started.elapsed());
        }
        _ => {
            eprintln!("pemakaian: probe <url> | download <url> <formatIds> <outDir> [mode]");
        }
    }
}
