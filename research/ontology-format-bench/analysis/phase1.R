# Phase 1 pre-registered analysis (MITHRIL-2898; docs/preregistration.md §5).
#
#   Rscript research/ontology-format-bench/analysis/phase1.R
#
# Input:  results/phase1/runs.csv (analysis/extract_runs.py)
# Output: results/phase1/analysis.json and results/phase1/analysis.txt
#
# Primary model, fitted per key contrast on the runs of the contrasted
# conditions restricted to the items in scope for all of them (§4 "Each
# contrast uses only the items that are in scope for both conditions"), and
# for C5 on every in-scope run:
#   correct ~ condition * loop + condition * model + family + (1 | item) + (1 | item:model)
# glmer (binomial, logit, bobyqa). Fallbacks on non-convergence or a singular
# fit, in the registered order: drop (1 | item:model); then drop the
# condition × model term. Contrasts: emmeans marginal odds ratios averaged
# over model, loop and family, 95 % CIs; Holm across the five Phase 1 key
# tests (C1 counts twice). Robustness: item-level bootstrap (10,000) of the
# accuracy difference and paired sign-flip tests on per-item mean accuracy;
# Kruskal–Wallis with Dunn–Bonferroni across the seven conditions.
suppressPackageStartupMessages({
  library(lme4)
  library(emmeans)
  library(jsonlite)
})
set.seed(20261130)

args <- commandArgs(trailingOnly = FALSE)
here <- dirname(normalizePath(sub("^--file=", "", args[grep("^--file=", args)])))
bench <- normalizePath(file.path(here, ".."))
out_dir <- file.path(bench, "results", "phase1")
d0 <- read.csv(file.path(out_dir, "runs.csv"), stringsAsFactors = FALSE)

n_jobs <- nrow(d0)
d <- subset(d0, out_of_scope == 0 & api_error == 0 & !is.na(correct))
d$condition <- factor(d$condition, levels = c("turtle", "owl-functional", "jsonld", "datalog", "m-v1", "m-v2c", "m-v2s"))
d$model <- factor(d$model)
d$family <- factor(d$family)
d$loop <- factor(ifelse(d$loop == 1, "on", "off"), levels = c("off", "on"))
d$item <- factor(d$item)

log_lines <- character()
say <- function(...) { s <- paste0(...); log_lines <<- c(log_lines, s); cat(s, "\n") }

fit_registered <- function(dd, with_condition = TRUE) {
  ctrl <- glmerControl(optimizer = "bobyqa", optCtrl = list(maxfun = 2e5))
  forms <- if (with_condition) list(
    full = correct ~ condition * loop + condition * model + family + (1 | item) + (1 | item:model),
    no_item_model = correct ~ condition * loop + condition * model + family + (1 | item),
    no_cond_model = correct ~ condition * loop + model + family + (1 | item)
  ) else list(
    full = correct ~ loop * model + family + (1 | item) + (1 | item:model),
    no_item_model = correct ~ loop * model + family + (1 | item),
    no_cond_model = correct ~ loop + model + family + (1 | item)
  )
  for (nm in names(forms)) {
    warn <- NULL
    fit <- withCallingHandlers(
      tryCatch(glmer(forms[[nm]], data = dd, family = binomial, control = ctrl), error = function(e) NULL),
      warning = function(w) { warn <<- c(warn, conditionMessage(w)); invokeRestart("muffleWarning") })
    if (!is.null(fit) && !isSingular(fit) && is.null(warn)) return(list(fit = fit, spec = nm, warnings = NULL))
    say("  fit '", nm, "' rejected: ", if (is.null(fit)) "error" else if (isSingular(fit)) "singular" else paste(warn, collapse = "; "))
  }
  # last registered glmer step kept, with its warnings reported (brms fallback not run)
  list(fit = fit, spec = paste0(nm, " (with warnings)"), warnings = warn)
}

item_boot <- function(dd, a, b, B = 10000) {
  m <- tapply(dd$correct, list(dd$item, dd$condition), mean)
  m <- m[complete.cases(m[, c(a, b)]), c(a, b), drop = FALSE]
  diff <- m[, a] - m[, b]
  boots <- replicate(B, mean(sample(diff, replace = TRUE)))
  flips <- replicate(B, mean(diff * sample(c(-1, 1), length(diff), replace = TRUE)))
  list(items = length(diff), diff = mean(diff), ci = unname(quantile(boots, c(.025, .975))),
       signflip_p = (sum(abs(flips) >= abs(mean(diff))) + 1) / (B + 1))
}

contrast_conditions <- function(id, a, b) {
  say("== ", id, ": ", a, " vs ", b)
  dd <- droplevels(subset(d, condition %in% c(a, b)))
  common <- intersect(unique(dd$item[dd$condition == a]), unique(dd$item[dd$condition == b]))
  dd <- droplevels(subset(dd, item %in% common))
  dd$condition <- factor(dd$condition, levels = c(a, b))
  f <- fit_registered(dd)
  em <- emmeans(f$fit, ~ condition)
  ct <- summary(contrast(em, list(c(1, -1)), adjust = "none"), infer = c(TRUE, TRUE), type = "response")
  acc <- tapply(dd$correct, dd$condition, mean)
  bt <- item_boot(dd, a, b)
  say("  model ", f$spec, "; items ", length(common), ", runs ", nrow(dd))
  say(sprintf("  accuracy %s %.3f, %s %.3f; OR %.2f [%.2f, %.2f], p = %.3g", a, acc[a], b, acc[b],
              ct$odds.ratio, ct$asymp.LCL, ct$asymp.UCL, ct$p.value))
  list(id = id, a = a, b = b, items = length(common), runs = nrow(dd), model = f$spec,
       warnings = f$warnings, accuracy = as.list(acc), odds_ratio = ct$odds.ratio,
       ci = c(ct$asymp.LCL, ct$asymp.UCL), p = ct$p.value, bootstrap = bt)
}

say("Phase 1 analysis: ", n_jobs, " jobs, ", sum(d0$out_of_scope), " out of scope, ",
    sum(d0$api_error), " API errors, ", nrow(d), " runs analysed")

res <- list(
  contrast_conditions("C1a", "m-v2s", "turtle"),
  contrast_conditions("C1b", "m-v2s", "owl-functional"),
  contrast_conditions("C2", "m-v2s", "m-v2c"),
  contrast_conditions("C3", "m-v2s", "m-v1")
)

# C5: loop vs no loop, all in-scope runs (condition kept in the model)
say("== C5: loop on vs off")
f5 <- fit_registered(d)
em5 <- emmeans(f5$fit, ~ loop)
ct5 <- summary(contrast(em5, list(on_vs_off = c(-1, 1)), adjust = "none"), infer = c(TRUE, TRUE), type = "response")
acc5 <- tapply(d$correct, d$loop, mean)
lo <- subset(d, loop == "on")
within <- c(r0 = mean(lo$correct_r0), r1 = mean(lo$correct_r1, na.rm = TRUE),
            r3 = mean(lo$correct_r3, na.rm = TRUE), r5 = mean(lo$correct_r5, na.rm = TRUE))
pi <- tapply(lo$correct - lo$correct_r0, lo$item, mean)
bw <- replicate(10000, mean(sample(pi, replace = TRUE)))
say("  model ", f5$spec)
say(sprintf("  accuracy off %.3f, on (final) %.3f; OR %.2f [%.2f, %.2f], p = %.3g",
            acc5["off"], acc5["on"], ct5$odds.ratio, ct5$asymp.LCL, ct5$asymp.UCL, ct5$p.value))
say(sprintf("  within loop arm: round 0 %.3f, 1 %.3f, 3 %.3f, 5 %.3f; r5 - r0 = %.3f [%.3f, %.3f] (item bootstrap)",
            within["r0"], within["r1"], within["r3"], within["r5"], mean(pi), quantile(bw, .025), quantile(bw, .975)))
res[[5]] <- list(id = "C5", a = "loop on", b = "loop off", runs = nrow(d), model = f5$spec, warnings = f5$warnings,
                 accuracy = as.list(acc5), odds_ratio = ct5$odds.ratio, ci = c(ct5$asymp.LCL, ct5$asymp.UCL),
                 p = ct5$p.value, within_loop = as.list(within),
                 r5_minus_r0 = list(diff = mean(pi), ci = unname(quantile(bw, c(.025, .975)))))

p_holm <- p.adjust(sapply(res, function(r) r$p), method = "holm")
for (i in seq_along(res)) res[[i]]$p_holm <- p_holm[i]
say("== Holm-adjusted p: ", paste(sprintf("%s %.3g", sapply(res, `[[`, "id"), p_holm), collapse = ", "))

# Robustness: Kruskal–Wallis + Dunn–Bonferroni over per-item mean accuracy (all seven conditions)
pim <- aggregate(correct ~ item + condition, data = d, FUN = mean)
kw <- kruskal.test(correct ~ condition, data = pim)
rk <- rank(pim$correct); N <- length(rk)
mr <- tapply(rk, pim$condition, mean); nn <- tapply(rk, pim$condition, length)
ties <- table(pim$correct); tc <- sum(ties^3 - ties) / (12 * (N - 1))
pairs <- combn(levels(d$condition), 2)
dunn <- apply(pairs, 2, function(p) {
  z <- (mr[p[1]] - mr[p[2]]) / sqrt((N * (N + 1) / 12 - tc) * (1 / nn[p[1]] + 1 / nn[p[2]]))
  c(a = p[1], b = p[2], z = unname(z), p_bonf = min(1, 2 * pnorm(-abs(z)) * ncol(pairs)))
})
say(sprintf("== Kruskal–Wallis over per-item accuracy: chi2 = %.2f, df = %d, p = %.3g", kw$statistic, kw$parameter, kw$p.value))

# Descriptives (exploratory)
desc <- aggregate(cbind(correct, syntax_ok, contract_ok, correct_r0, usd, tokens_out) ~ condition + model + loop,
                  data = d, FUN = mean)
fam <- aggregate(correct ~ condition + family, data = d, FUN = mean)

write_json(list(
  generated = format(Sys.time(), tz = "Asia/Tokyo", usetz = TRUE),
  jobs = n_jobs, out_of_scope = sum(d0$out_of_scope), api_errors = sum(d0$api_error), runs_analysed = nrow(d),
  key_contrasts = res,
  kruskal_wallis = list(chi2 = unname(kw$statistic), df = unname(kw$parameter), p = kw$p.value),
  dunn_bonferroni = as.data.frame(t(dunn)),
  descriptives = desc, by_family = fam,
  session = list(R = R.version.string, lme4 = as.character(packageVersion("lme4")),
                 emmeans = as.character(packageVersion("emmeans")))
), file.path(out_dir, "analysis.json"), auto_unbox = TRUE, digits = 6, pretty = TRUE)
writeLines(log_lines, file.path(out_dir, "analysis.txt"))
