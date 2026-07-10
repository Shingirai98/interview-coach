import { expect, test } from "@playwright/test";

const LESSON_2 = "/system-design/hotel-availability-pricing";

test.describe("lesson stepper (definition of done)", () => {
  test("lesson list shows both seeded lessons", async ({ page }) => {
    await page.goto("/system-design");
    await expect(page.getByTestId("lesson-foundations")).toBeVisible();
    await expect(page.getByTestId("lesson-hotel-availability-pricing")).toBeVisible();
  });

  test("user can open Lesson 2 and click through the visual model answer", async ({ page }) => {
    await page.goto(LESSON_2);
    await expect(page.getByRole("heading", { name: /Real-Time Hotel Availability/ })).toBeVisible();

    // Learn tab renders concept sections with inline diagrams
    await expect(page.getByText("Why this problem is hard")).toBeVisible();

    // Switch to the model answer stepper
    await page.getByTestId("tab-model-answer").click();
    await expect(page.getByTestId("step-counter")).toHaveText(/STEP 1 OF 8/);
    await expect(page.getByTestId("mermaid-diagram").locator("svg").first()).toBeVisible();

    // Click through every step; diagram re-renders each time
    for (let step = 2; step <= 8; step++) {
      await page.getByTestId("step-next").click();
      await expect(page.getByTestId("step-counter")).toHaveText(new RegExp(`STEP ${step} OF 8`));
      await expect(page.getByTestId("mermaid-diagram").locator("svg").first()).toBeVisible();
    }
    await expect(page.getByTestId("step-next")).toBeDisabled();

    // Keyboard navigation works
    await page.keyboard.press("ArrowLeft");
    await expect(page.getByTestId("step-counter")).toHaveText(/STEP 7 OF 8/);
    await page.keyboard.press("ArrowRight");
    await expect(page.getByTestId("step-counter")).toHaveText(/STEP 8 OF 8/);
  });

  test("practice tab shows the exercise prompt, rubric and answer box", async ({ page }) => {
    await page.goto(LESSON_2);
    await page.getByTestId("tab-practice").click();
    await expect(page.getByText(/Design the real-time hotel availability/)).toBeVisible();
    await expect(page.getByTestId("practice-answer")).toBeVisible();
    await expect(page.getByText("SLIs/SLOs, monitoring, alerting")).toBeVisible();
  });

  test("lesson 1 renders fully", async ({ page }) => {
    await page.goto("/system-design/foundations");
    await expect(
      page.getByRole("heading", { name: /Foundations: How to Answer/ }),
    ).toBeVisible();
    await page.getByTestId("tab-model-answer").click();
    await expect(page.getByTestId("step-counter")).toHaveText(/STEP 1 OF 6/);
    await expect(page.getByTestId("mermaid-diagram").locator("svg").first()).toBeVisible();
  });
});
