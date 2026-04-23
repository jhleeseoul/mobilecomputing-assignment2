# Mobile Computing and Its Applications (Spring 2026)
# Assignment 2: Data Inference App

**Prof. Youngki Lee**

**Deadline:** 11:59 pm, April 27th (Monday), 2026

---

## 1. Introduction

In this assignment, you will develop an app that captures two types of real-time data (similar to Assignment 1 but without the need for storage) and performs DNN inference on two types of data. Specifically, your tasks include converting models for mobile deployment (Section 3), conducting human activity recognition using acceleration data (Section 4), and conducting object classification using captured images (Section 5). Finally, you will write a detailed report including your implementation details, the design decisions behind them, and answers for Section 6. Figures 1-3 show the screenshots of the example application.

### Figure descriptions

- **Figure 1: Assignment 2 menu.**
  A simple menu screen titled *Mobile Computing and Its Applications* and *Assignment #2*. It contains two large buttons: **ACTIVITY RECOGNITION** and **CLASSIFICATION**.

- **Figure 2: Human Activity Recognition.**
  A human activity recognition screen with a top bar, **START** and **END** buttons, a central activity illustration, text showing the current predicted activity (for example, *Sitting*) and its confidence, and a line chart at the bottom plotting real-time acceleration values for the x, y, and z axes.

- **Figure 3: Object Classification.**
  An object classification screen with a **CAPTURE** button, a live or captured camera image shown in the main view, and text below it displaying the predicted object class (for example, *computer keyboard*) and its confidence.

---

Here are some of the instructions:

- You can refer to the Internet or use AI for implementation, but you need to code **ALONE**.
- We will **use the automated copy detector to check the possible plagiarism**. It is likely to mark a pair of codes as a copy if two students discuss the idea without looking at each other's code. Of course, we will evaluate the similarity of a pair compared to the overall similarity for the entire class.
- If we doubt that the code may be written by someone else or copied, we reserve the right to request an explanation.
- For the first event of plagiarism, you will get 0 marks for the specific assignment. You will fail the course and be reported to the dean if you copy others' code more than once.
- Homework needs to be submitted electronically on **ETL**. Please follow the submission guidelines (Section 2).
- **Honor Code:** This document is exclusively for Spring 2026, 4190.406B students with Professor, Youngki Lee at Seoul National University. Please request permission if you want to use this assignment materials for other purposes.

---

## 2. Submission Guidelines

- Name the project as **Assignment_2**.
- You must submit the converted TFLite models from section 3 by including them in the **"Assignment_2/app/src/main/assets"** directory.
- You must submit a document that explains your implementation and design with the answers for Section 6, along with your code. Name the document as **"Assignment_2_Report_20XX-XXXXX.pdf"** (your student ID).

**IMPORTANT:** You will **NOT** receive points for each feature without a detailed explanations of how you implemented it and why you made each design choice in document. TA will evaluate the assignment based on your document and implemented application.

- The app must be runnable on the TA's mobile devices. Please clearly state the environment you developed and tested the app (e.g., OS, SDK version, etc.) and how to run the app in the document.
- You are allowed to use Android with Java or Kotlin for implementation.
- Compress the whole directory and name the file **"20XX-XXXXX.zip"** (your student ID). You have to submit a single compressed file, not individual files. The directory structure should be as shown below.

```text
20XX-XXXXX.zip
└── Assignment_2
    ├── .gradle/...
    ├── .idea/...
    ├── gradle/...
    ├── app/...
    │   └── src/main/assets
    │       ├── activity_recognition_model.tflite
    │       ├── classification_model.tflite
    │       └── ...
    └── Assignment_2_Report_20XX-XXXXX.pdf
```

---

## 3. Model Preparation [1 Point]

The primary objective of this section is to take an existing TensorFlow [1] model and convert it into the TFLite format. This conversion is essential to optimize the model for mobile deployment while preserving its accuracy and functionality. The converted models will be used in sections 4 and 5 of this assignment. If you are not familiar with model conversion, please refer to the following link:

<https://www.tensorflow.org/lite/models/convert/convert_models>

### What's provided:

- A Keras model for human activity recognition (`activity_recognition_model.h5`)
- A Keras model for object classification (`classification_model.h5`)
- A list of activity labels (`activity_labels.txt`)
- A list of object class labels (`imagenet_labels.txt`)

### Mandatory Inclusions:

- A TFLite model for human activity recognition (`activity_recognition_model.tflite`)
- A TFLite model for object classification (`classification_model.tflite`)

### Requirements:

- Do not use a model other than the one we provided.
- Do not re-train or fine-tune the model; use the models as they are.

### 3.1 Model Details

#### 3.1.1 Activity Recognition Model

The provided activity recognition model is a lightweight CNN-based Human Activity Recognition (HAR) model [5]. This model is designed to process sensor data collected from a 3D accelerometer, specifically capturing data along the x, y, and z axes. Its primary purpose is to recognize various activities performed by the user.

Here are some key details about this model:

- **Sample Rate:** The training data is sampled at a rate of 20 samples per second [2].
- **Input Format:** The input data is structured in a `1*90*3*1` format, where:
  - `1` stands for the batch size.
  - `90` stands for the number of data points in the time series (about 4 seconds in length).
  - `3` stands for the three axes (x, y, and z) from the accelerometer.
  - `1` stands for the single-channel input.
- **Output Format:** The model outputs confidence values for each class in a `1*6` format, where `6` represents the number of distinct activity classes that the model can recognize: **Downstairs, Jogging, Sitting, Standing, Upstairs, and Walking**.

#### 3.1.2 Object Classification Model

The provided object classification model is based on the **MobileNetV2** [4], a well-known and efficient neural network architecture, pre-trained on the ImageNet dataset [3]. This model is designed to classify input images into a wide range of object categories.

Here are some key details about this model:

- **Input Format:** The model accepts images as input, and they should be formatted as **224x224** pixels with three color channels.
- **Output Format:** The model generates output in a `1*1000` format, meaning it can classify images into 1,000 object classes. Labels are provided in the `imagenet_labels.txt` file.

---

## 4. Human Activity Recognition [2 Points]

In this session, we will integrate the converted Human Activity Recognition model into a mobile application to create a real-time user activity recognition app. The goal is to use the model to recognize and display user activities based on real-time 3-axis acceleration data.

### 4.1 Features

The app's key functionalities are as follows.

1. **Start capture and inference (Button Press):** Start data capture and inference processes.
   - **Data capture:** Capture and Display real-time 3-axis acceleration data.
   - **Model inference:** Run inference and display the predicted class and confidence. *(1-2 optional, 1-3 mandatory).* 
2. **End capture and inference (Button Press):** Return to the state before capture started.

### Figure description

- **Figure 4: HAR User Flow.**
  The flow begins on a human activity recognition page in an idle state. When the user presses **START**, the app begins collecting acceleration data and running inference. The screen then shows the current predicted activity, a confidence value, a human activity illustration, and a continuously updated line chart of acceleration signals. After some period of capture and recognition, pressing **END** returns the page to the pre-capture state.

### 4.2 Implementation Details

**Mandatory Inclusions:**

- A Button to start acceleration data capturing and DNN inference.
- A Button to end acceleration data capturing and DNN inference.
- A TextView to display the inference results (predicted class and confidence value).
- A LineChart to display real-time acceleration XYZ data.

**Requirements:**

- Set data delay (sampling rate configuration) to `SENSOR_DELAY_UI`
- Utilize the sliding window method, with a setup that overlaps half of the data points.

### Figure description

- **Figure 5: Sliding window.**
  The figure illustrates overlapping inference windows over a stream of accelerometer data points. One window covers data points `0` to `90`, the next window begins halfway through at `45`, and subsequent windows continue with the same half-window overlap (for example around `90`, `180`, and `270`). The overlap region is explicitly highlighted to show that each new inference window reuses half of the previous window's data.

---

## 5. Object Classification [1 Points]

In this session, we will integrate a previously developed image classification model into a mobile application to create a real-time image classification app. The goal is to utilize the model to identify and display object categories based on real-time images captured by the device's camera.

### 5.1 Features

The app's key functionalities are as follows.

1. **Capture and inference (Button Press):** Capture the current image and run inference.
   - **Data capture:** Capture an image from the preview and display it on the ImageView.
   - **Model inference:** Run inference and display the predicted class and confidence.
2. **Preview (Continuous Execution):** Display real-time video collected by the camera.

### Figure description

- **Figure 6: Object Classification User Flow.**
  The flow starts on an object classification page showing a continuously updating live camera preview. When the user presses **CAPTURE**, the app captures the current frame, displays that image in the ImageView, and performs inference. The screen then shows the predicted object label and confidence under the captured image. The same process can be repeated for later captures with different objects.

### 5.2 Implementation Details

**Mandatory Inclusions:**

- A Button to trigger image capture and DNN inference.
- An ImageView to display the captured image.
- A TextView to display the inference results (predicted class and confidence value).
- A Preview to display real-time video.

**Requirements:**

- Do not save images to the device during run-time.
- Each time the capture button is pressed, image capture and DNN inference should occur.
- The preview should be automatically and continuously updated (not by pressing the button to initiate).
- All content in the ImageView and Preview should be correctly oriented.

---

## 6. Report [1 Points]

The following are writing questions that need to be addressed in the report.

### 6.1 Model Conversion [0.5 Points]

The TensorFlow model defined in the following code cannot be directly converted using the TFLite converter. Please attempt to convert the model into TFLite format and identify the line that triggers an error. Describe how the code should be modified to make it compatible for conversion. (Assume that the TensorFlow version used is `>= 2.7.0` and `<= 2.11.0`)

```python
import tensorflow as tf
from tensorflow.keras.layers import Input, Conv2D, DepthwiseConv2D, BatchNormalization, ReLU, Flatten, Dense
from tensorflow.keras.models import Model

input_layer = Input(shape=(224, 224, 3))
x = Conv2D(32, (3, 3), padding='same')(input_layer)
x = BatchNormalization()(x)
x = tf.sinh(x) / tf.cosh(x)
x = Conv2D(64, (3, 3), padding='same')(x)
x = BatchNormalization()(x)
x = tf.nn.relu6(x)
x = DepthwiseConv2D(16, (3, 3))(x)
x = BatchNormalization()(x)
x = ReLU()(x)
x = Flatten()(x)
x = Dense(64, activation='relu')(x)
output_layer = Dense(10, activation='softmax')(x)
model = Model(inputs=input_layer, outputs=output_layer)
```

### 6.2 Application Specification [0.5 Points]

**User Flow & UI Design:** Draw the user flow for using the implemented app and describe the functionalities of the UI components (e.g., buttons, texts, ...) on each page.

### Figure description

- **Figure 7: User Flow Example.**
  The example user flow begins from a main menu and branches into separate pages for the two assignment functions. One branch leads to the Human Activity Recognition flow, showing the idle recognition page and the active inference page. The other branch leads to the Object Classification flow, showing the preview page and example captured-object result pages. The figure is intended as an example of how to visually organize navigation between the menu and each task page in the report.

**Model Failure Case:** The provided model is known to achieve an accuracy of over 90% on the test dataset. However, upon running the app, it is evident that the inference accuracy is not as satisfactory. Suggest two potential reasons why the inference accuracy may decrease after deployment.

---

## References

[1] Martin Abadi, Ashish Agarwal, Paul Barham, Eugene Brevdo, Zhifeng Chen, Craig Citro, Greg S. Corrado, Andy Davis, Jeffrey Dean, Matthieu Devin, Sanjay Ghemawat, Ian Goodfellow, Andrew Harp, Geoffrey Irving, Michael Isard, Yangqing Jia, Rafal Jozefowicz, Lukasz Kaiser, Manjunath Kudlur, Josh Levenberg, Dandelion Mane, Rajat Monga, Sherry Moore, Derek Murray, Chris Olah, Mike Schuster, Jonathon Shlens, Benoit Steiner, Ilya Sutskever, Kunal Talwar, Paul Tucker, Vincent Vanhoucke, Vijay Vasudevan, Fernanda Viegas, Oriol Vinyals, Pete Warden, Martin Wattenberg, Martin Wicke, Yuan Yu, and Xiaoqiang Zheng. *TensorFlow: Large-scale machine learning on heterogeneous systems*, 2015. Software available from tensorflow.org.

[2] Pierluigi Casale. *User Identification From Walking Activity*. UCI Machine Learning Repository, 2014. DOI: <https://doi.org/10.24432/C5WC8S>.

[3] Jia Deng, Wei Dong, Richard Socher, Li-Jia Li, Kai Li, and Li Fei-Fei. *Imagenet: A large-scale hierarchical image database*. In 2009 IEEE Conference on Computer Vision and Pattern Recognition, pages 248-255, 2009.

[4] Mark Sandler, Andrew Howard, Menglong Zhu, Andrey Zhmoginov, and Liang-Chieh Chen. *Mobilenetv2: Inverted residuals and linear bottlenecks*. In 2018 IEEE/CVF Conference on Computer Vision and Pattern Recognition, pages 4510-4520, 2018.

[5] Shahnawax. *Github - shahnawax/har-cnn-keras: Human activity recognition using convolutional neural network in keras.*
