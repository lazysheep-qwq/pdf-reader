# Deep Learning-based AP Selection Method in Software-defined Networks

Miaomiao Duan $^{1,2}$ , Hui Zhi $^{1,2}$ , Lixia Yang $^{2}$

1 Key Laboratory of Intelligent Computing and Signal Processing of Ministry of Education, Anhui University, Hefei 230601, China.

2 School of Electronic and Information Engineering, Anhui University, Hefei 230601, China.

Corresponding author: Hui Zhi(e-mail: zhihui_0902@163.com)

Abstract-In the Software Defined Network (SDN), the terminal has been connected to the network in the process when an access point failure or damage, if the access point is not properly selected, it will lead to a decline in the quality of service applications. To address this problem, most traditional AP selection methods use access point selection based on received signal strength without take into account the channel and channel capacity of the access point access, while this paper uses Deep Neural Networks (DNN)-based access point (AP) selection method and considers the channel and channel capacity as part of the parameters. In the SDN controller, the received signal strength, throughput, number of connected devices, channel, and the channel capacity and access point performance quality are used as the input and label of the DNN, respectively. The analysis and simulation results show that the algorithm can select AP with better performance quality compared with the traditional AP selection method based on received signal strength, and the correct rate is significantly improved by  $5\%$  when compared with the AP selection method based on feedforward neural network. Meanwhile, the DNN-based access point selection method in SDN achieves flexible control of network traffic and balances the load of access points in the network.

Keywords—Software Defined Networks, AP selection methods, DNN, Access point performance quality

# I. INTRODUCTION

With the arrival of 5G, today's real-time application services such as mobile video conferencing, mobile video surveillance and mobile network communication have led to a dramatic increase in data service traffic[1], multiple Mobile Terminals (MTs) access the network at the same time, resulting in one Access Point (AP) connecting multiple MTs, overloading APs with network congestion, uneven data traffic distribution and low throughput.

The traditional mobile network architecture is divided into three layers: core layer, aggregation layer and access layer, which is a distributed network architecture. Traditional networks mostly integrate the control level and forwarding level (or data level) in the same device, such as routing algorithms to calculate the information between routers to get the routing table and then generate forwarding tables, control and forwarding data in the same router. SDN is an emerging architecture that breaks the traditional network architecture, not by adopting a distributed but a centralized network architecture. That is to say, the network control function is taken out from the forwarding device, and the control logic is centralized at the control level, which not only allows flexible configuration and management of the underlying physical devices, but also defines a new network function programmatically through the open interface provided by the controller, and then simply run it on the controller. Many hardware devices at the forwarding layer are controlled by the SDN controller, which separates the network forwarding layer from the control layer, making it

easier for the network to control and distribute data traffic anytime, anywhere.

Wireless communication network consists of several wireless access points connected for communication, when a mobile terminal is connected to a wireless access point in the wireless network in the process of access point failure or damage, the mobile terminal should select the best performing access point in the network in addition to the failed access point to connect and then communicate with the network, so AP selection in the network to connect with the mobile terminal is now a challenge. The literature [1] proposes an AP selection method based on Technique for Order Preference by Similarity to an Ideal Solution (TOPSIS) in Software Defined Wireless Network (SDWN), access point selection is carried out by constructing the proximity between the object to be evaluated and the ideal object according to AP parameters, which didn't take into account access channels and channel capacity. The literature [2] uses the AP selection based on Received Signal Strength Indicator (RSSI) in the traditional WLAN, which reduces the computational cost with joint clustering techniques and allowing a non-centralized implementation on the mobile client. The literature [3] uses dynamic selection strategies based on time-reversible continuous-time Markov chains to provide optimal channels and access points, aiming to maximize the total throughput and does not take into account RSSI-based issues. The literature [4] feeds forward a cognitive engine pre-trained by a neural network through environmental measurements, and after the training is completed, the mobile workstation uses the trained cognitive engine to determine the expected throughput of all available APs and selects the access point with the highest throughput, but does not consider the received signal strength as an indicator for AP selection. The literature [5] proposes a new AP selection scheme where first mobile traffic is classified into service types through a decision tree, prioritizes the service requests, implements an effective method to balance the load between APs, and The backhaul link state of the APs and the QoS requirements are considered, it also didn't take into account the access channel and channel capacity. In summary, it is found that the existing AP algorithms do not consider the access channel and channel capacity, while the channel plays a crucial role in the selection of the access point. Therefore, in this paper, the channel and the channel capacity are taken into account, and a deep neural network-based access point selection method is used in the SDN network to select the AP with the best performance quality. The DNN uses the received signal strength, throughput, the number of connected devices, the channel, and the channel capacity as input parameters. Using DNN can learn more complex nonlinear models to make the output more accurate, improve SDN network traffic distribution and balance the load of APs in the network.

# II. SYSTEM MODEL

As in Figure I, when one AP in the network is damaged or malfunctioned, the target mobile terminal will not be able to connect to the previous access point, so how to select the optimal AP for target terminal will be a big problem. At this time, if the current access point cannot reach its service request, the AP submits the request to the SDN controller through the Openflow protocol, detects and collects the AP information around the mobile terminal through its AP monitoring function, and generates a list of AP information to be selected in [6]. This information list is then passed to the AP selection module running on the host of the SDN controller, and the AP selection method in the module analyzes and judges the APs with good service quality within the service request range and issues commands to connect to the mobile terminal through the SDN.

![](images/a21969bcd256509ffd6e04c01492bac93dc7e6c57b494dd6757ddd77d7da56e8.jpg)  
Fig. 1. System model

- Received signal strength  $(R_{i})$ : The loss resulting of target terminal from the propagation of radio waves in space is caused by the radiated spread of the transmitted power and the propagation characteristics of the channel.

$$
R _ {\mathrm {i}} = P _ {\mathrm {t}} - L _ {\mathrm {i}} - A _ {i} + G _ {\mathrm {t}} + G _ {r} \tag {1}
$$

$$
L _ {i} = 2 0 \lg (f) + 2 0 \lg \left(d _ {i}\right) + 3 2. 4 \tag {2}
$$

where  $\mathrm{i}\in \{1,2,3,\dots ,\mathrm{n}\}$  , i denotes the i-th AP in the network; t then indicates the moment when the access point failure is to be selected;  $P_{\mathrm{i}}$  : RF transmit power at the transmitter at the moment t;  $G_{\mathrm{t}}$  : antenna gain at the transmitter at the moment t ;  $L_{\mathrm{i}}$  : path loss during signal reception at the i-th access point;  $A_{\mathrm{i}}$  : obstacle attenuation during signal reception at the i-th access point ;  $G_{r}$  : antenna gain at the receiving end; f : carrier frequency is usually discriminated according to the channel where the access point is located;  $d_{i}$  : the distance between the i-th access point and the mobile terminal.

-  $\mathrm{Throughput}(T_i)$ :  $T_i$  is a count of all frames sent and received by the i-th AP per unit time. Since the upper limit of throughput varies from one AP to another, the normalized throughput is used to measure it. The normalized throughput[6] is obtained by dividing the collected

throughput  $T_{\mathrm{i}}$  with the maximum throughput  $T_{\mathrm{max}_{\mathrm{i}}}$  known at the time of AP deployment.

- Number of connected devices  $(X_{i})$ : indicates the number of frames exchanged between target terminal and the i-th AP, which tells the current load of the AP.  
- Channel  $(K_{\mathrm{i}})$ : indicates the signal path between target terminal and the i-th access point based on the transmission medium, and most of the domestic channels are located in the frequency bands of 2.4GHz, 5.2GHz and 5.8GHz.  
- Channel capacity  $(C_i)$ : The maximum amount of information transmitted error-free by the i-th access point in the scrambled channel per unit time is an indicator of the transmission capacity of the scrambled channel, which is the maximum average information rate that the channel between target terminal and the i-th AP can transmit.

$$
C _ {i} = B _ {i} \log_ {2} \left(1 + \frac {S}{n _ {0} B _ {i}}\right) \tag {3}
$$

In the formula:  $B_{i}$  is the bandwidth of the channel accessed by the ith access point; S: the average signal power;  $\mathfrak{n}_0$ : the noise power spectral density;  $S / (\mathfrak{n}_0B)$  is called the signal-to-noise ratio.

- AP Performance Quality  $(Q_{i})$ :  $Q_{i}$  measures how well the AP performs.

$$
Q _ {i} = \alpha_ {1} R _ {i} \left(1 - X _ {i} / X _ {\max  _ {i}}\right) + \alpha_ {2} \left(1 - T _ {i} / T _ {\max  _ {i}}\right) + \alpha_ {3} C _ {i} \tag {4}
$$

$$
\alpha_ {1} + \alpha_ {2} + \alpha_ {3} = 1 \tag {5}
$$

In the formula:  $X_{\mathrm{max}_i}$  the maximum number of mobile terminals accessed by the i-th access point;  $\alpha_1, \alpha_2, \alpha_3$  is the set weight, indicating the importance of AP selection.

# III. AP SELECTION METHOD BASED ON DEEP NEURAL NETWORK

As in Figure II, this paper uses deep neural networks in deep learning for AP method selection. The AP selection method based on DNN is divided into two steps, which are data generation preprocessing and screening iteration of labels[7].

![](images/08e04d75029776949e082f989785d83db28c98af09139c4304f36f6c55eadd03.jpg)  
Fig.2.DEEP NEURAL NETWORK

# A. Data pre-processing

Before feeding the data into the DNN model framework, the data are pre-processed and the dataset and the corresponding AP selection scheme are used as the input and output of the DNN. Since the received signal strength, throughput, number of connected devices, channel and capacity of the channel in which the AP is located are known as DNN inputs, in this paper, the combined quality  $\mathbf{Q}^{[6]}$  of each parameter in the access point is used as the label for training the deep neural network.

After processing the data, a threshold value  $Q_{n}$  is set, and if it is less than the threshold value, the label is set as 0, otherwise it is 1. Therefore, the input parameters are generated as feature vectors and then transformed into feature matrices, and the optimal AP selection scheme corresponds to the maximum Q value, which corresponds to the generation of feature matrices, thus generating a dataset corresponding to the combination of feature matrices and optimal AP, and using  $75\%$  of the data as a training set and the remaining  $25\%$  as a test set for testing.

# B. DNN-based AP selection

Firstly, the general framework of the deep neural network model is built, and Z hidden layers are used between the input and output layers of the neural network, with different numbers of neurons in different hidden layers, and the rectified linear unit (ReLU) is used as the activation function. The feature matrix obtained from the training set with the classification label Q as the input of the first layer corresponds to the output of

$$
\mathrm {Y} _ {\mathrm {i}} ^ {1} = \max  \left(W ^ {1} \mathrm {Y} _ {\mathrm {i}} ^ {0} + b _ {1}, 0\right) \tag {6}
$$

In the formula:  $\mathbf{i}\in \{1,2,3,\dots ,n\}$  , i denotes the i-th AP in the network;  $W^{1}\in R^{N*1}$  is the training weight of the first layer of the deep neural network;  $\mathtt{b}_1\in R^{N^* 1}$  is the training bias of the first layer of the deep neural network, and  $Y_{\mathrm{i}}^{0}\in \left[R_{i},T_{i},X_{i},K_{i},C_{i}\right]^{T}$  is the feature matrix composed of the individual parameters of the i-th AP as input.

For the  $z$ -th hidden layer  $(0 < z < Z)$ , the output vector  $Y_{i}^{z-1}$  of the  $z$ -th layer is used as the input vector of the  $z$ -th layer, and the corresponding output of the  $z$ -th layer is

$$
\mathrm {Y} _ {\mathrm {i}} ^ {z} = \max  \left(W ^ {z} \mathrm {Y} _ {\mathrm {i}} ^ {z - 1} + b _ {z}, 0\right) \tag {7}
$$

For the last layer, a flexible maximum transfer function is used to characterize the elements of the output vector, and the output is

$$
Y _ {i} ^ {Z} = \operatorname {s o f t m a x} \left(W ^ {1} Y _ {i} ^ {Z - 1} + b _ {Z}, 0\right) \tag {8}
$$

The process of iterating Equation (6) to Equation (8), based on the minimum cross-entropy loss sum function (Loss) to continuously train the weights and bias values of each layer, is represented by the function as follows.

$$
Z _ {\mathrm {i}} \left(W ^ {\mathrm {z}}, b ^ {z}\right) = \sum_ {M = 1} ^ {M} \widetilde {\mathrm {Y}} _ {\mathrm {i}} ^ {\mathrm {Z}} (\mathrm {m}) \ln \left[ \widetilde {\mathrm {Y}} _ {\mathrm {i}} ^ {\mathrm {Z}} (\mathrm {m}) \right] \tag {9}
$$

In the formula:  $\widetilde{\mathrm{Y}}_{\mathrm{i}}^{\mathrm{Z}}(\mathrm{m})$  is the expected value based on the classification label, then for the test set only need to use the trained DNN framework to input the new feature vector composed of each parameter to solve and obtain the m-value of maximum  $\widetilde{\mathrm{Y}}_{\mathrm{i}}^{\mathrm{Z}}$ , that is, to obtain the optimal AP.

# IV. SIMULATION VERIFICATION AND ANALYSIS

In order to verify the rationality and effectiveness of the DNN-based AP selection method proposed in this paper, a dataset containing the received signal strength, throughput, the number of connected devices, the located channel and channel capacity is first generated in the PyCharm platform, and the dataset contains the information of 500 access points. The dataset is divided into  $75\%$  of the training data and  $25\%$  of the test data. After packing the data into iterations of the DNN algorithm in the deep learning framework Pytorch, the number of hidden layers is determined to be 4, and the number of neural units in the first hidden layer is 50, the number of neural units in the second hidden layer is 100, the number of units in the third hidden layer is 140, and the number of hidden neural units in the fourth hidden layer is 180 through continuous adjustment and improvement. In the label generation process, the received signal strength and load are considered more important than the normalized throughput and the remaining capacity of the channel in the AP performance quality Q. Therefore, we set  $\alpha_{1} = 0.5, \alpha_{2} = 0.3, \alpha_{3} = 0.2$ .

In the case that the number of access points and the location of mobile terminals are determined, the relation between the iteration times and the accuracy rate of AP selection method based on DNN is shown in Figure III. The accuracy rate of the test set is slightly lower than that of the training set. The relation between iteration times and accuracy of AP selection method based on feedforward neural network (FNN) and DNN is shown in Figure IV. By comparison, the AP selection method based on DNN has about  $5\%$  higher accuracy than the AP selection method based on FNN. This is because DNN can learn more complex nonlinear models. Compared with FNN, which uses several weight coefficient matrices w and bias vector b to perform a series of linear operations and activation operations with the input vector x, DNN not only performs a series of linear operations and activation operations, but also chooses a loss function to measure the loss between the output calculated and the real training samples[8].

![](images/6169e99b44e4476aa9f3c0e1391ef1487a6a374f33e416a07d6fa3af032f9a28.jpg)  
Fig. 3. Accuracy of DNN training set and test set

![](images/615c53468ac3037af3580d23ad56fbdb896f3050a8426ee20bf5ebafcb06a2aa.jpg)  
Fig. 4. Relationship between the number of iterations and the correct rate

Figure V shows the comparison of AP performance quality between dnN-based AP selection algorithm and traditional RSSI-based AP selection method in the same data set. The loss value of obstacles in the signal receiving process is set to 30dB, the threshold value of the received signal strength is -90dBm, and the throughput threshold  $Q_{n}$  is 40. If the strength is less than -90dBm or the throughput is greater than 40, then Q is 0, otherwise it is calculated according to formula(4). The performance quality threshold in the training set is set to -25, and the label is set to 1 when  $Q_{i}$  is greater than the threshold and not 0, otherwise the label is 0. And if the transmit power is 40w, the AP selection method used in this paper is not very different from the traditional AP selection method that only considers RSSI. The farther the propagation distance is, the smaller the received signal strength, while the larger the Q value of the method adopted in this paper, the more obvious the advantages.

![](images/4b194b17974f49e62a1eec2867f88230d9117e51f6042639388fde7afda27ba7.jpg)  
Fig. 5. Relationship between RSSI and AP quality Q for the same data set

# V. CONCLUSION

In this paper, we consider the application of deep neural network-based AP selection method in software-defined network to solve the problem of changing of the network configuration, and use DNN to quickly select the next best access point for the mobile terminal in case of service demand change or failure of an access point in the network. The SDN controller in the software-defined network collects information about all APs in the network and provides real-time information feedback, then takes the received signal strength, throughput, number of mobile terminals accessed, channel, and the channel capacity as input, and calculates the Q value for the corresponding label to quickly

select the optimal AP excepting for the faulty AP. The deep neural network-based access point selection method considers not only the received signal strength, throughput and the number of connected devices, but also the channel and channel capacity. Simulation results show that deep neural network-based access point selection method gives priority to APs with better overall performance in the selection process than the traditional AP selection method. At the same time, the method in this paper has a higher correct rate than the feedforward neural network AP selection method. Therefore, the use of deep learning-based AP selection method in SDN is more conducive to the selection of optimal APs by integrating various parameters in the access points, while balancing the load of APs and improving the flexible control of SDN.

# ACKNOWLEDGMENT

This research is supported by the National Natural Science Foundation of China (62001001, UA2120457, 62071003, 41874174, 61901004), the Natural Science Foundation of Anhui Province (1508085QF125, 2008085MF186), the College Natural Science Research Project of Anhui Province (KJ2016A042); the University Synergy Innovation of Program of Anhui Province (GXXT-2020-050), the Key Basic Research Projects of the State Administration of Science, Technology and Industry for National Defense, and the Collaborative Innovation Program of Universities in Anhui Province (GXXT-2021-028).

# REFERENCES

[1] Peng Dachuan, Yang Xin, Tang Ivana, Zhang Xiao, Fan Base. Dual network channel mutual backup wireless access point switching scheme in software-defined wireless networks[J]. Computer Science,2021,48(S1):427-431+437.  
[2] M. A. Youssef, A. Agrawala and A. Udaya Shankar, "WLAN location determination via clustering and probability distributions," Proceedings of the First IEEE International Conference on Pervasive Computing and Communications, 2003. (PerCom 2003). , 2003, pp. 143-150, doi: 10.1109/PERCOM.2003.1192736.  
[3] T. Kimura, K. Hirata and M. Muraguchi, "Dynamic access-point selection method using Markov approximation," 2017 International Conference on Information Networking (ICOIN), 2017, pp. 332-337, doi: 10.1109/ICOIN.2017.7899454.  
[4] B. Bojovic, N. Baldo and P. Dini, "A Neural Network based cognitive engine for IEEE 802.11 WLAN Access Point selection," 2012 IEEE Consumer Communications and Networking Conference (CCNC), 2012, pp. 864-868, doi: 10.1109/CCNC.2012.6181180.  
[5] D. Lee and C. S. Hong, "Access point selection algorithm for providing optimal AP in SDN-based wireless network," 2017 19th Asia-Pacific Network Operations and Management Symposium (APNOMS), 2017, pp. 362-365, doi: 10.1109/ APNOMS.2017.8094148.  
[6] Du Ye. Research and implementation of SDN-based mobility management technology[D]. Nanjing University of Posts and Telecommunications,2020.  
[7] Wang Honggang, Sun Mingyue, Jian Yanhong, Mi Na. Deep learning-based deep access point selection method in power IoT learning-based cell-free access point selection method[J]. Modern Electricity, 2021, 38(05):529-534.  
[8] Huang Yi, Sun Shiyu, Duan Xiusheng and Chen Zhigang, "A study on Deep Neural Networks framework," 2016 IEEE Advanced Information Management, Communicates, Electronic and Automation Control Conference (IMCEC), 2016, pp. 1519-1522, doi: 10.1109/IMCEC.2016.7867471.